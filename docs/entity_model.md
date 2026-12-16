# Entity Model

## Entity Relationship Diagram

```mermaid
erDiagram
    TALLER ||--o{ INSCRIPCION : "recibe"
```

### TALLER

Actividad de extensión con nombre, fechas y cupo que recibe inscripciones.

| Attribute | Description | Data Type | Length/Precision | Validation Rules |
|-----------|-------------|-----------|------------------|------------------|
| id | Identificador único del taller | Long | 19 | Primary Key, Sequence |
| nombre | Nombre del taller | String | 100 | Not Null |
| fecha_inicio | Fecha de inicio del taller | Date | - | Not Null |
| fecha_limite_inscripcion | Última fecha para inscribirse, inclusive | Date | - | Not Null |
| fecha_alta | Fecha en que se dio de alta el taller | Date | - | Not Null |
| cupo | Cantidad máxima de inscripciones vigentes | Integer | 10 | Not Null, Min: 1, Max: 100 |
| inscripciones_cerradas | Indica si el bedel cerró manualmente las inscripciones del taller | Boolean | 1 | Not Null |
| version | Versión para bloqueo optimista | Long | 19 | Not Null |

**Constraints:** La fecha de alta es anterior a la fecha límite de inscripción y la fecha límite de inscripción no es posterior a la fecha de inicio del taller. Un taller tiene inscripción abierta cuando la fecha actual es menor o igual a la fecha límite de inscripción y el bedel no cerró manualmente sus inscripciones. Solo un taller con inscripción abierta puede pasar a tener inscripciones cerradas manualmente; el cierre no modifica el cupo ni las inscripciones existentes.

### INSCRIPCION

Vínculo entre un participante y un taller, vigente hasta su cancelación.

| Attribute | Description | Data Type | Length/Precision | Validation Rules |
|-----------|-------------|-----------|------------------|------------------|
| id | Identificador único de la inscripción | Long | 19 | Primary Key, Sequence |
| taller_id | Taller al que pertenece la inscripción | Long | 19 | Not Null, Foreign Key (TALLER.id) |
| nombre | Nombre del participante | String | 100 | Not Null |
| documento | Documento que identifica al participante | String | 9 | Not Null |
| estado | Vigencia de la inscripción | String | 20 | Not Null, Values: VIGENTE, CANCELADA |

**Constraints:** La cantidad de inscripciones en estado VIGENTE de un taller no supera su cupo. El par taller y documento es único entre inscripciones en estado VIGENTE. Solo una inscripción en estado VIGENTE puede pasar a CANCELADA.
