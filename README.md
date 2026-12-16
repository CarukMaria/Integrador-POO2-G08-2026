# Integrantes del grupo:
- Amarilla, Aldana Abigail Itatí 
- Benítez, José Bautista
- Caruk, María Eugenia
- Gonzalez, Diego Agustin
- Ruthlein, Martin Francisco

# Talleres

Aplicación web de gestión de inscripciones a talleres de extensión para el personal de bedelía, desarrollada en el marco del Trabajo Integrador de Programación Orientada a Objetos II (UNaM).

Permite dar de alta talleres, inscribir participantes respetando cupo y unicidad por documento, cancelar inscripciones vigentes, consultar inscriptos y cerrar manualmente las inscripciones de un taller antes de su fecha límite.

## Stack

- Java 21
- Spring Boot 4 (Spring MVC, Spring Data JPA)
- JTE (plantillas HTML precompiladas en servidor)
- H2 en memoria + Flyway
- JUnit 5, MockMvc, ArchUnit y Playwright

## Requisitos

- JDK 21
- Maven Wrapper incluido (`./mvnw`)
- `git` y `opencode` (requeridos únicamente para ejecutar skills de AIUP con `./ejecutar.sh`)

## Ejecución

Iniciar la aplicación en `http://localhost:8080`:

```bash
./mvnw spring-boot:run
```

Ejecutar pruebas unitarias y de servidor:

```bash
./mvnw test
```

Ejecutar la suite completa, incluidas las pruebas de integración y navegador `*IT`, mediante Failsafe:

```bash
./mvnw verify
```

## Estructura y documentación

La fuente de verdad del proyecto es `docs/` en la raíz. La carpeta `referencia/` conserva la consigna y el material original de la cátedra.

- `docs/vision.md`: problema y alcance del sistema.
- `docs/requirements.md` y `docs/use_cases/`: requisitos y casos de uso (`UC-001` a `UC-005`).
- `docs/entity_model.md`: modelo de entidades y restricciones.
- `docs/adr/`: decisiones de arquitectura vinculantes.
- `referencia/consignas/Integrador.pdf`: enunciado completo del integrador.
- `referencia/consignas/ejecutar.md`: guía de uso de `ejecutar.sh`.

## Decisiones de diseño

- **ADR-001:** límites transaccionales en servicios (`@Transactional`); `open-in-view` desactivado.
- **ADR-002:** dominio rico; las reglas de negocio viven en las entidades y no dependen de Spring ni de JTE.
- **ADR-003:** control de concurrencia optimista sobre `Taller` (`@Version`).
- **ADR-004:** marco HTML compartido en `src/main/jte/layout/marco.jte`.
- **ADR-005:** paquetes planos por capa bajo `edu.unam.talleres` (`controlador`, `servicio`, `modelo`, `repositorio`, `dto`), sin ciclos y verificados con ArchUnit.
- **ADR-006:** la consulta de inscriptos representa la ausencia con `Optional`.
- **ADR-007:** el estado de inscripción se modela con `EstadoInscripcion`.
- **ADR-008:** los conflictos de bloqueo optimista se traducen a una excepción de dominio fuera de la transacción.
- **ADR-009:** la fecha actual se obtiene de un `Clock` inyectado (`America/Argentina/Buenos_Aires`); las entidades no usan `LocalDate.now()`.
- **ADR-010:** el cierre de inscripciones (`UC-005`) se incorpora a la barra lateral en `/talleres/cerrar` (`activo = "cerrar"`, extendiendo `ADR-004`), con confirmación transaccional, bloqueo optimista (`ADR-003`/`ADR-008`) y `Clock` inyectado (`ADR-009`).

## Extensiones elegidas

- **Cerrar las inscripciones de un taller (`UC-005` / `FR-005`):** permite al bedel cerrar manualmente las inscripciones de un taller abierto antes de su fecha límite de inscripción. El taller cerrado deja de admitir nuevas inscripciones y de ofrecerse en `UC-002`, conservando intactos su cupo y las inscripciones vigentes existentes.

## Flujo de trabajo con AIUP

Todo cambio funcional o de diseño sigue el orden del enunciado (etapas 1 a 5) e ingresa de a uno en `main`. Las tareas pendientes, sus dependencias y los responsables asignados se consultan en [GitHub Issues](https://github.com/CarukMaria/Integrador-POO2-G08-2026/issues).

1. Configurar nombre de autor en Git (`git config user.name`) y actualizar `main` (`git pull`) antes de correr cualquier skill.
2. Registrar y commitear primero los cambios en `docs/` (especificación o ADR).
3. Ejecutar el skill correspondiente con `./ejecutar.sh` desde la raíz (con el árbol de Git limpio), por ejemplo:
   ```bash
   ./ejecutar.sh implement UC-001
   ./ejecutar.sh spring-boot-test UC-001
   ./ejecutar.sh playwright-test UC-001
   ```
4. Revisar el diff generado (`git show`) antes de integrar. No editar ni borrar archivos de `registro/`.
5. Coordinar el orden de corridas en el issue correspondiente para evitar colisiones de numeración en `registro/`.
