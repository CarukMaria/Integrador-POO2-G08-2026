# Glossary — Talleres

| Term | Definition | Avoid |
|------|------------|-------|
| Bedel | Persona de bedelía que opera la aplicación. Es el único actor. | Usuario, Administrador |
| Taller | Actividad de extensión con nombre, fecha de inicio del taller, fecha límite de inscripción y cupo que nace abierta y recibe inscripciones. | Curso |
| Participante | Persona que se inscribe a un taller, identificada por nombre y documento. | Alumno, Cliente |
| Inscripción | Vínculo entre un participante y un taller. Es vigente hasta que se cancela; cancelada queda como constancia sin vigencia. | Anotación, Registro, Reserva |
| Cupo | Cantidad máxima de inscripciones vigentes que admite un taller. Entero mayor que cero y menor o igual que cien. | Capacidad, Vacante |
| Documento | Dato que identifica a un participante y distingue si la misma persona ya está vigente en el taller. | DNI, Cédula |
| Fecha de inicio del taller | Fecha en la que comienza el taller. | Fecha del taller |
| Fecha límite de inscripción | Última fecha en la que se permite inscribir, inclusive; es posterior a la fecha de alta y menor o igual a la fecha de inicio del taller. | Fecha de corte |
| Fecha de alta | Fecha en que se da de alta el taller; la toma el sistema al confirmar el alta (fecha actual del Clock inyectado, ADR-009) y es anterior a la fecha límite de inscripción. | Fecha de creación |
| Inscripción abierta | Estado del taller en el que la fecha actual provista por el Clock inyectado (ADR-009) es menor o igual a su fecha límite de inscripción y el bedel no lo cerró manualmente. | Abierto sin límite |
| Inscripción cerrada | Estado del taller en el que ya no admite nuevas inscripciones porque el bedel lo cerró manualmente o porque pasó su fecha límite de inscripción. | |
