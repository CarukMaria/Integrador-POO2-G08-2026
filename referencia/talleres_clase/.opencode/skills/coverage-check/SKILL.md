---
name: coverage-check
description: >
  Audita un UC-* o un TC-* contra el código y las pruebas JTE y entrega la
  matriz de cobertura. No escribe archivos. Obra derivada de la auditoría
  de aiup-vaadin-jooq y aiup-angular-jpa.
---

<!--
Copyright 2025-2026 Simon Martinelli and the AI Unified Process contributors.
Part of the AI Unified Process — https://unifiedprocess.ai
Licensed under the Apache License, Version 2.0. See LICENSE and NOTICE.

Obra derivada. La lista de comprobación vive en agents/uc-coverage.md.
Ver CHANGES.md.
-->

# Auditoría de cobertura

## Instrucciones

Audita `$ARGUMENTS` y entregá el informe. No corrijas lo que encuentres y no
edites `**Status:**`.

La lista de comprobación está en `agents/uc-coverage.md`, en la raíz de este
plugin. Si esa ruta no está en el proyecto, buscala con
`**/agents/uc-coverage.md`. No la repitas acá. Este skill solo resuelve el
argumento, delega y muestra el informe.

## Argumentos

| Token | Significado |
| --- | --- |
| `UC-001`, `UC001` o una ruta | Caso a auditar |
| `TC-001`, `TC001` | Recorrido a auditar |
| `implementation` o `code` | Solo código |
| `tests` o `test` | Solo pruebas |
| sin modo | Los dos |
| `wip` o `work in progress` | El trabajo abierto es pendiente, no un defecto. No informes deriva. |

Decí en una línea lo que resolviste (`Auditando UC-004, modo both.`). Si el id
no tiene archivo en `docs/use_cases/` ni en `docs/test_cases/`, listá los
parecidos y preguntá. No audites una especificación reconstruida desde el código.

En una frase, «¿UC-001 está implementado?» no estrecha el modo: corré los dos.

## Delegación

Pasale al agente `uc-coverage` solo el id, el modo y, si aplica, `wip`:

```text
UC-004 both
UC-004 tests wip
TC-001 both
```

Mostrá el informe tal cual. Ofrecé el skill que cierra cada hueco
(`/implement`, `/spring-boot-test`, `/playwright-test`) y no lo ejecutes
salvo que te lo pidan.
