# El problema

En la facultad, la inscripción a los talleres de extensión se anota en papel o en planillas sueltas. Se supera el cupo, la misma persona queda anotada dos veces y nadie sabe con certeza quién sigue inscripto. El resultado es tiempo perdido en la bedelía y talleres que arrancan con la lista mal armada.

# La visión

Se propone una aplicación web simple que registre cada taller y cada inscripción, y que impida superar el cupo o anotar dos veces a la misma persona. Dar de alta un taller, inscribir, cancelar y consultar la lista debe poder hacerse desde la bedelía, sin planillas.

# Quiénes participan

La aplicación la usa la bedelía, abierta en esa máquina. Hay un solo actor, el bedel. No hay usuarios, contraseñas, roles ni inicio de sesión.

- **Bedel**: da de alta un taller, inscribe a un participante, cancela una inscripción vigente, cierra las inscripciones de un taller y consulta los inscriptos de un taller.

# Los talleres

Cada taller tiene nombre, fecha de inicio, fecha límite de inscripción y cupo. El cupo es un entero mayor que cero. Al darlo de alta, el taller nace abierto y puede recibir inscripciones hasta su fecha límite o hasta que el bedel lo cierre manualmente.

# La inscripción

El bedel inscribe a un participante, con nombre y documento, en un taller abierto que todavía tiene lugar y cuya fecha límite de inscripción no venció.

Reglas:

- No se inscribe si las inscripciones vigentes ya cubren el cupo.
- La misma persona no queda dos veces vigente en el mismo taller. La persona se reconoce por el documento.
- No se inscribe si el taller está cerrado o si ya pasó su fecha límite de inscripción.

# La cancelación

El bedel cancela una inscripción vigente. El lugar vuelve al cupo. La inscripción no se borra: queda registro de que existió y deja de estar vigente. Solo se puede cancelar una inscripción vigente.

# La consulta

El bedel consulta los inscriptos de un taller para saber quién sigue vigente.

# El cierre de inscripciones

El bedel cierra la inscripción de un taller abierto antes de su fecha límite. Un taller cerrado ya no admite nuevas inscripciones. Solo se pueden cerrar los talleres que están abiertos.
