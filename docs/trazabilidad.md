# Trazabilidad del integrador

**Estado:** corrección implementada, probada y mergeada en `main` mediante el PR #19 (`ffbacfd`); verificación post-merge OK.  
**Fecha de auditoría:** 2026-12-16  
**Rama auditada:** `main`  
**Commit auditado:** `a6d338a`  
**Alcance:** corridas de `ejecutar.sh`, archivos de `registro/` y commits de skills.

---

## 1. Regla principal

La consigna dice: **“No editen ni borren los archivos de `registro/`: son parte de la entrega.”**

Por lo tanto:

- **No** se edita ningún archivo de `registro/`.
- **No** se borra ningún archivo de `registro/`.
- **No** se re-exporta dentro de `registro/` para “completar” archivos históricos.
- **No** se inventa contenido faltante.
- **No** se reescribe la historia de git.
- Lo que quedó incompleto se documenta en este archivo, fuera de `registro/`.

La prioridad deja de ser “reparar los archivos viejos” y pasa a ser:

1. **Preservar `registro/` tal como está.**
2. **Documentar con precisión qué falta y por qué no se toca.**
3. **Corregir `ejecutar.sh` para que no vuelva a generar registros incompletos.**
4. **Dejar evidencia de que las corridas futuras sí quedan completas.**

---

## 2. Veredicto

Al momento de la auditoría inicial (commit `a6d338a`), la trazabilidad histórica **no estaba aprobada**. Hay una mejora parcial en las corridas nuevas, pero persisten problemas históricos visibles:

- 12 archivos `.export.json` vacíos.
- 1 archivo `.export.json` ausente.
- 23 de 32 `.txt` sin respuesta del agente ni herramientas usadas.
- Un commit histórico con comando y metadata incorrectos.
- Cuatro commits históricos de Playwright con el comando mutilado por Git Bash.
- Cambios de código fuera del flujo de `ejecutar.sh`.

Estos problemas **no se pueden corregir sin editar `registro/` o reescribir historia**, y ambas cosas están descartadas. Por eso el plan no promete un 100% histórico: promete **preservar la evidencia, documentar la brecha y corregir el proceso**.

### 2.1 Estado de implementación

Al 2026-12-16, en la rama `fix/trazabilidad-registros` y luego mergeado en `main` con el PR #19 (commit `ffbacfd`):

- `ejecutar.sh` fue corregido para validar el export antes de guardarlo, generar el `.txt` desde la sesión y fallar de forma visible si el export queda vacío o inválido.
- El script ya no crea un `.export.json` vacío.
- Se evitó la conversión de rutas de Git Bash al armar el mensaje del commit.
- Se probó el script en un repositorio temporal con un `opencode` simulado:
  - con export válido: generó `.txt`, `.export.json` y commit correctos;
  - con export vacío: terminó con código 1, no creó `.export.json` y dejó el error registrado en el `.txt`.
- También se probó el parser con un `.export.json` real del repositorio (`registro/032-playwright-test-UC-002.export.json`) en un repositorio temporal: generó 54 líneas de herramientas y no tocó el registro original.
- `registro/` histórico no fue modificado ni borrado.
- Se realizó una corrida real con `./ejecutar.sh coverage-check UC-001`:
  - generó `registro/033-coverage-check-UC-001.txt` con 32 líneas de herramientas y respuesta del agente;
  - generó `registro/033-coverage-check-UC-001.export.json` válido, con 10 mensajes;
  - el commit `3526ed1` quedó con `Modelo`, `Sesión`, `Registro` y `Export`;
  - no modificó código del proyecto;
  - no modificó ni borró registros históricos.

La rama se subió a GitHub, se abrió el PR #19 y se mergeó en `main` como `ffbacfd`.

### 2.2 Verificación post-merge

Realizada el 2026-12-16 sobre `main` en `ffbacfd`:

- `git status`: árbol limpio y rama al día con `origin/main`.
- `./mvnw -q test`: **98 pruebas, 0 errores, 0 fallos, 0 omitidas** (según reportes de Surefire).
- `git log --all --diff-filter=MD --name-status -- registro`: **vacío**; no se modificó ni borró ningún registro histórico.
- Único cambio en `registro/` en el merge: altas (`A`) de `033-coverage-check-UC-001.txt` y `033-coverage-check-UC-001.export.json`.
- PR #19 mergeado en `main` como `ffbacfd`.

---

## 3. Hallazgos

### 3.1 Exports vacíos o ausentes

Archivos `.export.json` vacíos:

```text
012, 013, 014, 015, 016, 017, 018, 019, 020
021, 022, 023
```

Archivo ausente:

```text
003
```

Las sesiones asociadas, según los `.txt`, son:

| Registro | Sesión |
|---|---|
| 012 | `ses_d867042a1ffed4vuGNFoBskOD0` |
| 013 | `ses_d8668241bffeUAwvrBexmoCZ1o` |
| 014 | `ses_d8664eb0bffe7i1JLsgqMSKhch` |
| 015 | `ses_d83d84ae9ffen6xcNumi2JahkQ` |
| 016 | `ses_d83d6dcd0ffe042W73BlKxqyMK` |
| 017 | `ses_d83d6dcd0ffe042W73BlKxqyMK` |
| 018 | `ses_d83cfdac4ffeTXcCLSEGQdai2z` |
| 019 | `ses_d83ce14fcffeK2THxAEtavINVI` |
| 020 | `ses_d83ccf4f4ffe1QAA3qExgB5lRK` |
| 021 | `ses_d82395ceaffeuVEJVTBvtMAs87` |
| 022 | `ses_d822acb38ffeBKYFWGCUH7frz3` |
| 023 | `ses_d8223c77fffeVQ5807FPsuHDRd` |
| 003 | sin sesión registrada |

**Tratamiento:** no se re-exportan dentro de `registro/`. Se listan acá para que el docente vea exactamente qué falta y por qué no se modificó.

### 3.2 `.txt` incompletos

Tienen solo cabecera, sin respuesta del agente ni líneas de herramientas:

```text
001, 002, 003, 008, 009, 010, 011, 012, 013, 014, 015
021, 022, 023, 024, 025, 026, 027, 028, 029, 030, 031, 032
```

**Tratamiento:** no se completan a mano ni se regeneran dentro de `registro/`. Se documenta la limitación y se corrige el script para las próximas corridas.

### 3.3 El script sigue generando registros incompletos

- `021–023` terminaron con código 0 pero con export vacío.
- `024–032` tienen export válido, pero el `.txt` quedó sin respuesta ni herramientas.
- Esto indica que el problema no está resuelto y puede repetirse.

**Tratamiento:** esta es la corrección crítica. Sin arreglar el script, la próxima corrida vuelve a fallar.

### 3.4 Commits históricos fuera de formato

- `279e63a`: el registro `004-continuar` dice `continuar ses_d8f13f...`, pero el commit dice `/spring-boot-test UC-001` y no incluye `Modelo`, `Sesión` ni `Registro`.
- `07afa4f`, `35d7648`, `dd4a84b`, `6125092`: usan `C:/Program Files/Git/playwright-test UC-XXX` en lugar de `/playwright-test UC-XXX`.

**Tratamiento:** no se reescribe historia. Se documentan en el mapa de la sección 5.

### 3.5 Cambios de código fuera del flujo

Commits que tocan código, pruebas o migraciones sin registro de skill:

```text
140e39e, d6fc913, 63785d5
600e35e, 951a58c, 955c65c, e8b76c7
```

**Tratamiento:** se documentan como cambios manuales o como cambios que no pasaron por `ejecutar.sh`. No se les inventa un registro retroactivo.

---

## 4. Plan de corrección

### Etapa 0 — Preparación

1. Crear una rama de trabajo:

   ```bash
   git switch -c fix/trazabilidad-registros
   ```

2. Crear un tag de respaldo:

   ```bash
   git tag auditoria-trazabilidad-2026-12-16
   ```

3. No tocar `main` directamente. Todo va por pull request.

### Etapa 1 — Preservar `registro/`

Verificar que no se modifica ni se borra nada:

```bash
git log --all --diff-filter=MD --name-status -- registro
```

El resultado debe ser vacío.

También conviene guardar evidencia en este archivo:

- fecha de la verificación;
- comando ejecutado;
- resultado;
- commit auditado.

**Criterio:** `registro/` queda exactamente como está. No se “arregla” ningún archivo histórico.

### Etapa 2 — Documentar la brecha

Actualizar este archivo con:

- lista de exports vacíos y ausente;
- lista de `.txt` incompletos;
- sesiones que no se re-exportan y por qué;
- mapa de commits históricos;
- commits de código fuera del flujo;
- aclaración explícita: **no se modificó `registro/` por respeto a la consigna**.

Esto no reemplaza los archivos faltantes, pero deja transparente qué pasó y evita que parezca un descuido oculto.

### Etapa 3 — Endurecer `ejecutar.sh`

Esta es la corrección crítica y la única que puede evitar que el problema se repita.

Cambios mínimos:

1. Exportar la sesión a un archivo temporal.
2. Verificar que no esté vacío.
3. Verificar que sea JSON válido.
4. Generar el `.txt` desde el export, no desde el stream de eventos.
5. Si el export falla:
   - escribir el error en el `.txt`;
   - no commitear un `.export.json` vacío;
   - terminar con error visible.
6. Evitar la conversión de rutas de Git Bash:
   - `MSYS_NO_PATHCONV=1`
   - o `MSYS2_ARG_CONV_EXCL='*'`
   - o `git commit -F` con archivo temporal.
7. Mantener siempre el cuerpo del commit:

   ```text
   Modelo: ...
   Sesión: ...
   Registro: ...
   ```

8. No permitir `--amend` manual ni commits que mezclen corridas.

### Etapa 4 — Probar el script corregido

En una rama descartable o en una copia del proyecto:

1. Correr una skill que no modifique código de producción.
2. Verificar que el `.txt` tenga respuesta y herramientas.
3. Verificar que el `.export.json` no esté vacío y sea JSON válido.
4. Verificar que el commit tenga `Modelo`, `Sesión` y `Registro`.
5. Verificar que el mensaje del commit coincida con el comando.

Si la prueba se hace en el repositorio real, se agrega un registro nuevo; no se toca ninguno de los históricos.

### Etapa 5 — Verificación final

Ejecutar:

```bash
./mvnw test
git status
git log --all --diff-filter=MD --name-status -- registro
```

Verificar:

- `registro/` sin modificaciones ni borrados.
- `docs/trazabilidad.md` actualizado.
- `ejecutar.sh` corregido.
- Una corrida nueva de prueba con `.txt` completo y `.export.json` válido.
- `./mvnw test` en verde.
- `git status` limpio.

### Etapa 6 — Pull request

Commits sugeridos:

```text
docs(trazabilidad): registra auditoría y plan de corrección
fix(ejecutar): valida export y genera txt desde la sesión
docs(trazabilidad): actualiza estado y evidencia
```

Título del PR:

```text
Trazabilidad: preserva registros históricos y corrige ejecutar.sh
```

La descripción del PR debe explicar:

1. Qué problema había.
2. Qué se corrigió en el script.
3. Qué no se pudo corregir y por qué.
4. Que `registro/` **no se modificó** por respeto a la consigna.
5. Cómo se verificó.
6. Cómo se relaciona con la trazabilidad.

---

## 5. Mapa de commits históricos

| Commit | Comando real | Registro | Tratamiento |
|---|---|---|---|
| `07afa4f` | `/playwright-test UC-001` | `008` | Documentar; no reescribir |
| `35d7648` | `/playwright-test UC-002` | `009` | Documentar; no reescribir |
| `dd4a84b` | `/playwright-test UC-003` | `010` | Documentar; no reescribir |
| `6125092` | `/playwright-test UC-004` | `011` | Documentar; no reescribir |
| `279e63a` | `continuar ses_d8f13f...` | `004` | Documentar; no reescribir |
| `140e39e` | manual / sin registro | — | Documentar como cambio manual |
| `d6fc913` | manual / sin registro | — | Documentar como cambio manual |
| `63785d5` | manual / sin registro | — | Documentar como cambio manual |
| `600e35e` | manual / sin registro | — | Documentar como cambio manual |
| `951a58c` | manual / sin registro | — | Documentar como cambio manual |
| `955c65c` | manual / sin registro | — | Documentar como cambio manual |
| `e8b76c7` | manual / sin registro | — | Documentar como cambio manual |

---

## 6. Criterios de aceptación

La corrección se considera terminada cuando:

- `registro/` no tiene archivos modificados ni borrados.
- `docs/trazabilidad.md` documenta cada brecha histórica.
- `ejecutar.sh` valida el export y no commitea archivos vacíos.
- Una corrida nueva de prueba genera `.txt` completo y `.export.json` válido.
- `./mvnw test` pasa.
- `git status` queda limpio.
- El PR explica qué se corrigió, qué no y por qué no se tocó `registro/`.

**Aclaración:** no se promete que los 32 registros históricos queden completos, porque eso requeriría editar `registro/`. Se promete que la brecha queda documentada y que el proceso queda corregido.

---

## 7. Registro de avance

| Etapa | Estado |
|---|---|
| Auditoría inicial | Hecha |
| Plan de corrección | Hecho |
| Preservar `registro/` | Verificado: sin modificaciones ni borrados |
| Documentar brecha | Hecho |
| Endurecer `ejecutar.sh` | Hecho |
| Probar script corregido | Hecho con export simulado, export real y corrida real de OpenCode (`coverage-check UC-001`) |
| Verificación final | Hecha en `main` post-merge: `./mvnw test` OK (98 pruebas) y `registro/` sin `M`/`D` |
| Pull request | PR #19 mergeado en `main` como `ffbacfd` |

---

## 8. Qué se le muestra al docente

1. Este archivo `docs/trazabilidad.md` con la auditoría, el plan y la explicación de por qué no se tocó `registro/`.
2. La evidencia de que `registro/` no fue modificado:
   ```bash
   git log --all --diff-filter=MD --name-status -- registro
   ```
3. El diff de `ejecutar.sh` con la validación del export.
4. Una corrida nueva de prueba con `.txt` completo y `.export.json` válido.
5. La salida de `./mvnw test`.
6. El PR #19 (mergeado como `ffbacfd`) con la explicación de qué se corrigió y qué no.

La idea es que el docente vea que el equipo:

- respetó la consigna;
- no ocultó los faltantes;
- documentó la brecha;
- corrigió el proceso para que no vuelva a pasar.

---

## 9. Detalle de la corrección de `ejecutar.sh`

La versión corregida:

1. Ejecuta `opencode` y captura el stream de eventos.
2. Extrae el ID de sesión.
3. Exporta la sesión con `opencode session export`.
4. Si el export no existe, está vacío o no es JSON válido:
   - no guarda un `.export.json` vacío;
   - escribe el error en el `.txt`;
   - termina con código 1.
5. Si el export es válido, genera el `.txt` desde los mensajes de la sesión:
   - respuesta del agente;
   - herramientas usadas y su estado.
6. Agrega siempre `Sesión: ...` y, si hubo error, `Export: error - ...`.
7. Commitea con `Modelo`, `Sesión`, `Registro` y `Export`.
8. Evita la conversión de rutas de Git Bash con `MSYS_NO_PATHCONV=1` y `MSYS2_ARG_CONV_EXCL='*'` al commitear.

Pruebas realizadas en `/tmp/opencode/` con un `opencode` simulado:

- **Caso válido:** generó `.txt` con `[read] ... -> completed` y respuesta, `.export.json` no vacío y commit `/playwright-test UC-001`.
- **Caso export vacío:** terminó con código 1, no creó `.export.json` y dejó `Export: error - ...` en el `.txt`.
- **Caso export real:** usando `registro/032-playwright-test-UC-002.export.json`, generó 54 líneas de herramientas, conservó el export y no modificó el registro original.
- **Corrida real:** `./ejecutar.sh coverage-check UC-001` generó `registro/033-*` con 32 líneas de herramientas, export válido de 10 mensajes y commit `3526ed1`; el árbol quedó limpio y no se modificó ningún registro histórico.

No se agregaron registros de prueba artificiales al repositorio real; el único registro nuevo es el de la corrida real de verificación.

