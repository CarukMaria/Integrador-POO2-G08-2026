# Cómo usar `ejecutar.sh`

`ejecutar.sh` corre un skill de AIUP con opencode y deja constancia de lo que hizo:

- guarda la salida del agente y la sesión completa en `registro/`;
- hace un commit con lo que cambió el skill y su registro, con el comando en el mensaje (por ejemplo, `/implement UC-002`).

Todas las corridas de skills del integrador se hacen con este script.

## Preparación (una vez por equipo)

1. Tener instalados `git` y `opencode`. En Windows, usen **Git Bash**.
2. Tener el proyecto Talleres en el repositorio git del equipo. Si todavía no es un repositorio, créenlo con un primer commit del proyecto tal como lo recibieron:

   ```bash
   git init
   git add .
   git commit -m "Talleres: punto de partida"
   ```

3. Copiar `ejecutar.sh` a la raíz del proyecto Talleres, junto a `pom.xml`.
4. Darle permiso de ejecución y commitearlo:

   ```bash
   chmod +x ejecutar.sh
   git add ejecutar.sh
   git commit -m "Agrega ejecutar.sh"
   ```

5. Verificar que cada integrante tenga configurado su nombre en git (`git config user.name`), porque el commit queda a su nombre.

## Uso

Desde la raíz del proyecto:

```bash
./ejecutar.sh implement UC-002
./ejecutar.sh spring-boot-test UC-002
./ejecutar.sh playwright-test TC-001
./ejecutar.sh use-case-spec UC-005
```

El primer argumento es el skill, sin la barra; el resto son sus argumentos. Cada corrida tarda entre uno y varios minutos.

Al terminar, el script muestra el final de la respuesta del agente, el archivo de registro y el commit creado.

### Antes de correr: commit de `docs/`

El script **no corre si hay cambios sin commit**. Así, el commit del skill tiene solo lo que hizo el skill. El flujo de cada cambio queda así:

```bash
# 1. Cambian la especificación o escriben la ADR (a mano o con un skill)
git add docs/
git commit -m "ADR-005: los paquetes se organizan por capa"

# 2. Corren el skill que genera el código
./ejecutar.sh implement UC-001

# 3. Revisan el diff del commit que creó el script
git show
```

### Si el agente hace una pregunta

A veces el agente termina con una pregunta; por ejemplo, si un caso de uso está en estado `Draft`. El script muestra cómo responderle en la misma sesión:

```bash
./ejecutar.sh --continuar ses_XXXXXXXX "Sí, el caso está aprobado; seguí."
```

La respuesta queda como una corrida más en `registro/`, con su propio commit.

### Otro modelo

Por defecto se usa `opencode/deepseek-v4.1-flash-free`. Si deja de estar disponible, o quieren usar otro:

```bash
MODELO=proveedor/modelo ./ejecutar.sh implement UC-002
```

El modelo usado queda anotado en el registro y en el commit.

## Qué queda en el repositorio

```text
registro/
  001-implement-UC-001.txt           comando, modelo, horario, respuesta del agente y herramientas que usó
  001-implement-UC-001.export.json   la sesión completa de opencode
  002-spring-boot-test-UC-001.txt
  ...
```

Y en `git log`, un commit por corrida:

```text
/spring-boot-test UC-001
/implement UC-001
ADR-005: los paquetes se organizan por capa
```

## Problemas comunes

| Mensaje | Qué hacer |
|---|---|
| `Hay cambios sin commit` | Commiteen los cambios pendientes (o descártenlos) y vuelvan a correr. |
| `No se encuentra opencode` | Instalen opencode, o abran una terminal nueva para que quede en el `PATH`. |
| `No hay .opencode/` | Corran el script desde la raíz del proyecto Talleres. |
| El modelo no responde o da error | Prueben con otro modelo (`MODELO=...`). La corrida fallida queda registrada igual. |
| `(sin python: …)` en el registro | No es un error: el detalle completo está en el `.export.json`. |

No editen ni borren los archivos de `registro/`: son parte de la entrega.
