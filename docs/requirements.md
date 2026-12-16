# Requirements — Talleres

Source: `docs/vision.md`. Single actor (bedel), no login.
Project convention: user stories in Spanish as
`Como [rol], quiero [objetivo] para que [beneficio].`

## Functional Requirements

| ID | Title | User Story | Priority | Status |
|----|-------|------------|----------|--------|
| FR-001 | Dar de alta un taller | Como bedel, quiero dar de alta un taller con nombre, fecha de inicio del taller, fecha límite de inscripción y cupo para que los participantes puedan inscribirse. La fecha de alta es la fecha actual provista por el Clock inyectado (ADR-009) y debe cumplirse: fecha de alta < fecha límite de inscripción <= fecha de inicio del taller. | High | Open |
| FR-002 | Inscribir un participante | Como bedel, quiero inscribir a un participante con nombre y documento en un taller con inscripción abierta y con lugar para que quede como inscripto vigente. Solo se ofrecen talleres con inscripción abierta y la inscripción se permite hasta la fecha límite de inscripción, inclusive. La misma persona no queda dos veces vigente en el mismo taller; se reconoce por el documento. | High | Open |
| FR-003 | Cancelar una inscripción | Como bedel, quiero cancelar una inscripción vigente para que el lugar vuelva al cupo y se conserve constancia de que existió. | High | Open |
| FR-004 | Consultar inscriptos | Como bedel, quiero consultar los inscriptos vigentes de un taller para que sepa quién sigue inscripto. | High | Open |
| FR-005 | Cerrar las inscripciones de un taller | Como bedel, quiero cerrar las inscripciones de un taller abierto antes de su fecha límite de inscripción para que ese taller deje de admitir nuevas inscripciones. Solo se pueden cerrar los talleres que están abiertos. | High | Open |

## Non-Functional Requirements

| ID | Title | Requirement | Category | Priority | Status |
|----|-------|-------------|----------|----------|--------|
| NFR-001 | Tiempo de respuesta | Cada página de la aplicación debe responder en menos de 2 segundos en la máquina de bedelía. | Performance | High | Open |
| NFR-002 | Mensajes comprensibles | Todo rechazo de una regla de negocio debe mostrar un mensaje en español en la misma pantalla, sin perder los datos ingresados. | Usability | High | Open |

## Constraints

| ID | Title | Constraint | Category | Source | Priority | Status |
|----|-------|------------|----------|--------|----------|--------|
| C-001 | Plataforma de ejecución | El backend debe ejecutarse en Java 21 con Spring Boot en un único módulo Maven. | Technical | | High | Open |
| C-002 | Persistencia | La persistencia debe usar Spring Data JPA con H2 y migraciones Flyway, con `ddl-auto=validate` y `open-in-view=false`. | Technical | | High | Open |
| C-003 | Presentación | La interfaz debe implementarse con Spring MVC y plantillas JTE con Bootstrap 5.3.3 dentro del marco `layout/marco.jte`. | Technical | | High | Open |
| C-004 | Sin seguridad | La aplicación no debe tener usuarios, contraseñas, roles, sesión ni Spring Security. | Technical | | High | Open |
