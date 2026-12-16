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

{
  echo "Comando: $DESCRIPCION"
  echo "Modelo: $MODELO"
  echo "Inicio: $(date '+%Y-%m-%d %H:%M:%S')"
} > "$BASE.txt"
echo "Ejecutando $DESCRIPCION con $MODELO (puede tardar varios minutos)..."
opencode run --format json -m "$MODELO" ${OPCIONES[@]+"${OPCIONES[@]}"} "${MENSAJE[@]}" > "$EVENTOS"
CODIGO=$?
echo "Fin: $(date '+%Y-%m-%d %H:%M:%S')  código de salida: $CODIGO" >> "$BASE.txt"

# Texto legible: lo que dijo el agente y las herramientas que usó (si hay python).
PY="$(command -v python3 || command -v python || true)"
if [ -n "$PY" ]; then
  "$PY" - "$EVENTOS" >> "$BASE.txt" <<'EOF'
import json, sys
print()
for linea in open(sys.argv[1], encoding='utf-8'):
    try:
        ev = json.loads(linea)
    except ValueError:
        continue
    parte = ev.get('part') or {}
    if parte.get('type') == 'text' and parte.get('text'):
        print(parte['text'].rstrip()); print()
    elif parte.get('type') == 'tool':
        estado = parte.get('state') or {}
        e = estado.get('input') or {}
        print(f"[{parte.get('tool')}] {e.get('filePath') or e.get('command') or e.get('pattern') or ''} -> {estado.get('status')}")
EOF
else
  echo "(sin python: el detalle está en $BASE.export.json)" >> "$BASE.txt"
fi

SESION=$(grep -o '"sessionID":"[^"]*"' "$EVENTOS" | head -1 | cut -d'"' -f4)
rm -f "$EVENTOS"
if [ -n "$SESION" ]; then
  echo "Sesión: $SESION" >> "$BASE.txt"
  opencode session export "$SESION" > "$BASE.export.json" 2>/dev/null
fi

# Commit con lo que cambió el skill y su registro.
git add -A
if [ -n "$(git diff --cached --name-only -- . ':(exclude)registro')" ]; then
  RESUMEN="$DESCRIPCION"
else
  RESUMEN="$DESCRIPCION (sin cambios en el proyecto)"
fi
git commit -q -m "$RESUMEN" -m "Modelo: $MODELO
Sesión: ${SESION:-desconocida}
Registro: $BASE.txt"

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
