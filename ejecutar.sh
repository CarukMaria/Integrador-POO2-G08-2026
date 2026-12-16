#!/usr/bin/env bash
# Integrador de POO II: ejecuta un skill de AIUP con opencode, guarda el registro
# en registro/ y hace un commit con lo que cambió el skill.
#
# Uso (desde la raíz del proyecto):
#   ./ejecutar.sh implement UC-002            corre /implement UC-002
#   ./ejecutar.sh spring-boot-test UC-002     corre /spring-boot-test UC-002
#   ./ejecutar.sh --continuar ses_XXXX "Sí, el caso está aprobado"
#                                             responde a una pregunta del agente
#                                             en la misma sesión
# Otro modelo:
#   MODELO=proveedor/modelo ./ejecutar.sh implement UC-002
#
# Ver ejecutar.md.
set -u
MODELO="${MODELO:-opencode/deepseek-v4.1-flash-free}"

EVENTOS=""
EXPORT_TMP=""
BODY=""
limpiar() {
  [ -n "${EVENTOS:-}" ] && rm -f "$EVENTOS"
  [ -n "${EXPORT_TMP:-}" ] && rm -f "$EXPORT_TMP"
  [ -n "${BODY:-}" ] && rm -f "$BODY"
}
trap limpiar EXIT

if [ $# -lt 1 ]; then
  sed -n '2,14p' "$0" | sed 's/^# \{0,1\}//'
  exit 1
fi
if ! command -v opencode >/dev/null 2>&1; then
  echo "No se encuentra opencode. Instálenlo antes de seguir." >&2
  exit 1
fi
RAIZ="$(git rev-parse --show-toplevel 2>/dev/null)" || {
  echo "Este directorio no es un repositorio git." >&2
  exit 1
}
cd "$RAIZ" || exit 1
if [ ! -d .opencode ]; then
  echo "No hay .opencode/ en $RAIZ: corran el script desde el proyecto Talleres." >&2
  exit 1
fi
if [ -n "$(git status --porcelain)" ]; then
  echo "Hay cambios sin commit. Commiteen primero (por ejemplo, los cambios de docs/)" >&2
  echo "para que el commit del skill tenga solo lo que hizo el skill:" >&2
  git status --short >&2
  exit 1
fi

# Qué se ejecuta
if [ "$1" = "--continuar" ]; then
  [ $# -ge 3 ] || { echo "Uso: ./ejecutar.sh --continuar ses_XXXX \"respuesta\"" >&2; exit 1; }
  SESION_PREVIA="$2"; shift 2
  RESPUESTA="$*"
  DESCRIPCION="continuar $SESION_PREVIA: $RESPUESTA"
  ETIQUETA="continuar"
  OPCIONES=(--session "$SESION_PREVIA")
  MENSAJE=("$RESPUESTA")
else
  SKILL="$1"; shift
  ARGS="$*"
  DESCRIPCION="/$SKILL $ARGS"
  ETIQUETA="$SKILL-$(printf '%s' "$ARGS" | tr -c 'A-Za-z0-9_-' '_' | cut -c1-40 | sed 's/_*$//')"
  OPCIONES=()
  MENSAJE=("@$SKILL $ARGS")
fi

# Nombre del registro: registro/NNN-etiqueta.*
mkdir -p registro
N=$(find registro -maxdepth 1 -name '[0-9][0-9][0-9]-*.txt' | wc -l)
NNN=$(printf '%03d' $((N + 1)))
BASE="registro/$NNN-${ETIQUETA%-}"
EVENTOS="$(mktemp)"
EXPORT_TMP="$(mktemp)"
BODY="$(mktemp)"

{
  echo "Comando: $DESCRIPCION"
  echo "Modelo: $MODELO"
  echo "Inicio: $(date '+%Y-%m-%d %H:%M:%S')"
} > "$BASE.txt"
echo "Ejecutando $DESCRIPCION con $MODELO (puede tardar varios minutos)..."
opencode run --format json -m "$MODELO" ${OPCIONES[@]+"${OPCIONES[@]}"} "${MENSAJE[@]}" > "$EVENTOS"
CODIGO=$?
echo "Fin: $(date '+%Y-%m-%d %H:%M:%S')  código de salida: $CODIGO" >> "$BASE.txt"

PY="$(command -v python3 || command -v python || true)"
if [ -z "$PY" ]; then
  echo "Advertencia: no se encontró python; el .txt no podrá incluir el detalle de la sesión." >&2
fi

# Extrae el ID de sesión del stream de eventos.
SESION=""
if [ -n "$PY" ]; then
  SESION=$("$PY" - "$EVENTOS" <<'PY'
import json, sys
for linea in open(sys.argv[1], encoding='utf-8', errors='replace'):
    try:
        ev = json.loads(linea)
    except ValueError:
        continue
    for fuente in (ev, ev.get('part') or {}):
        for clave in ('sessionID', 'sessionId', 'session_id'):
            valor = fuente.get(clave)
            if isinstance(valor, str) and valor:
                print(valor)
                raise SystemExit
PY
)
fi
if [ -z "$SESION" ]; then
  SESION=$(grep -o '"sessionID"[[:space:]]*:[[:space:]]*"[^"]*"' "$EVENTOS" | head -1 | sed 's/.*"\([^"]*\)"$/\1/')
fi

validar_export() {
  [ -s "$1" ] || return 1
  if [ -n "$PY" ]; then
    "$PY" - "$1" <<'PY'
import json, sys
try:
    datos = json.load(open(sys.argv[1], encoding='utf-8'))
except Exception:
    raise SystemExit(1)
if not isinstance(datos, dict):
    raise SystemExit(1)
mensajes = datos.get('messages')
if not isinstance(mensajes, list) or not mensajes:
    raise SystemExit(1)
PY
  else
    grep -q '"messages"' "$1" || return 1
  fi
}

# Exporta la sesión completa y la valida antes de guardarla.
EXPORT_ERROR=""
if [ -n "$SESION" ]; then
  if opencode session export "$SESION" > "$EXPORT_TMP" 2>/dev/null && validar_export "$EXPORT_TMP"; then
    mv "$EXPORT_TMP" "$BASE.export.json"
    chmod 644 "$BASE.export.json"
  elif opencode export "$SESION" > "$EXPORT_TMP" 2>/dev/null && validar_export "$EXPORT_TMP"; then
    mv "$EXPORT_TMP" "$BASE.export.json"
    chmod 644 "$BASE.export.json"
  else
    EXPORT_ERROR="no se pudo exportar la sesión o el export quedó vacío"
    rm -f "$EXPORT_TMP"
  fi
else
  EXPORT_ERROR="opencode no informó una sesión"
fi

# Texto legible: lo que dijo el agente y las herramientas que usó.
if [ -s "$BASE.export.json" ] && [ -n "$PY" ]; then
  "$PY" - "$BASE.export.json" > "$BODY" <<'PY'
import json, sys

def resumen(entrada):
    for clave in ('filePath', 'path', 'command', 'pattern', 'query', 'url', 'id', 'description'):
        valor = entrada.get(clave)
        if isinstance(valor, str) and valor:
            return valor.replace('\n', ' ')[:200]
    return ''

datos = json.load(open(sys.argv[1], encoding='utf-8'))
for mensaje in datos.get('messages', []):
    if mensaje.get('type') != 'assistant':
        continue
    for parte in (mensaje.get('content') or mensaje.get('parts') or []):
        tipo = parte.get('type')
        if tipo == 'text' and parte.get('text'):
            print(parte['text'].rstrip())
            print()
        elif tipo == 'tool':
            estado = parte.get('state') or {}
            nombre = parte.get('name') or parte.get('tool') or 'tool'
            print(f"[{nombre}] {resumen(estado.get('input') or {})} -> {estado.get('status', '')}")
PY
elif [ -s "$BASE.export.json" ]; then
  echo "(sin python: el detalle está en $BASE.export.json)" > "$BODY"
elif [ -n "$PY" ]; then
  "$PY" - "$EVENTOS" > "$BODY" <<'PY'
import json, sys

def resumen(entrada):
    for clave in ('filePath', 'path', 'command', 'pattern', 'query', 'url', 'id', 'description'):
        valor = entrada.get(clave)
        if isinstance(valor, str) and valor:
            return valor.replace('\n', ' ')[:200]
    return ''

for linea in open(sys.argv[1], encoding='utf-8', errors='replace'):
    try:
        ev = json.loads(linea)
    except ValueError:
        continue
    parte = ev.get('part') or {}
    if parte.get('type') == 'text' and parte.get('text'):
        print(parte['text'].rstrip())
        print()
    elif parte.get('type') == 'tool':
        estado = parte.get('state') or {}
        nombre = parte.get('tool') or parte.get('name') or 'tool'
        print(f"[{nombre}] {resumen(estado.get('input') or {})} -> {estado.get('status', '')}")
PY
else
  echo "(sin python y sin export: no se pudo reconstruir la salida)" > "$BODY"
fi

if [ ! -s "$BODY" ] || ! grep -q '[^[:space:]]' "$BODY"; then
  echo "(sin respuesta del agente ni herramientas)" > "$BODY"
  EXPORT_ERROR="${EXPORT_ERROR:-la sesión no contiene respuesta ni herramientas}"
fi

{
  echo
  cat "$BODY"
  echo "Sesión: ${SESION:-desconocida}"
  if [ -n "$EXPORT_ERROR" ]; then
    echo "Export: error - $EXPORT_ERROR"
  fi
} >> "$BASE.txt"

if [ -n "$EXPORT_ERROR" ]; then
  CODIGO=1
fi

# Commit con lo que cambió el skill y su registro.
git add -A
if [ -n "$(git diff --cached --name-only -- . ':(exclude)registro')" ]; then
  RESUMEN="$DESCRIPCION"
else
  RESUMEN="$DESCRIPCION (sin cambios en el proyecto)"
fi

CUERPO="$({
  printf 'Modelo: %s\n' "$MODELO"
  printf 'Sesión: %s\n' "${SESION:-desconocida}"
  printf 'Registro: %s\n' "$BASE.txt"
  if [ -n "$EXPORT_ERROR" ]; then
    printf 'Export: error - %s\n' "$EXPORT_ERROR"
  else
    printf 'Export: %s\n' "$BASE.export.json"
  fi
})"

# MSYS_NO_PATHCONV evita que Git Bash/MSYS convierta el comando que empieza
# con "/" en una ruta Windows dentro del mensaje del commit.
MSYS_NO_PATHCONV=1 MSYS2_ARG_CONV_EXCL='*' git commit -q -m "$RESUMEN" -m "$CUERPO"

echo
sed -n '/^$/,$p' "$BASE.txt" | grep -v '^\[' | tail -20
echo
echo "Registro: $BASE.txt"
echo "Commit:   $(git log -1 --format='%h %s')"
if [ -n "$SESION" ]; then
  echo "Si el agente hizo una pregunta, respondan con:"
  echo "  ./ejecutar.sh --continuar $SESION \"respuesta\""
fi
exit $CODIGO
