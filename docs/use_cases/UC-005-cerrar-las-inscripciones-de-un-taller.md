# Use Case: Cerrar las inscripciones de un taller

## Overview

**Use Case ID:** UC-005  
**Use Case Name:** Cerrar las inscripciones de un taller  
**Primary Actor:** Bedel  
**Goal:** Cerrar las inscripciones de un taller abierto para que deje de admitir nuevas inscripciones  
**Trigger:** El bedel decide cerrar las inscripciones de un taller abierto  
**Status:** Approved  

**Requirements:** [FR-005, NFR-001, NFR-002, C-001, C-002, C-003, C-004](../requirements.md)

## Preconditions

- Existe al menos un taller dado de alta por UC-001.

## Main Success Scenario

1. El bedel solicita cerrar las inscripciones de un taller.
2. El sistema muestra los talleres con inscripción abierta.
3. El bedel elige el taller y confirma el cierre de sus inscripciones.
4. El sistema comprueba que el taller siga con inscripción abierta.
5. El sistema deja el taller con inscripción cerrada y muestra la confirmación.

## Alternative Flows

### A1: No hay talleres con inscripción abierta

**Trigger:** Ningún taller tiene inscripción abierta (step 2)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que no hay talleres con inscripción abierta.
2. Use case ends.

### A2: El bedel abandona el cierre

**Trigger:** El bedel decide no cerrar las inscripciones de ningún taller (step 3)  
**Flow:**

1. El sistema descarta el cierre.
2. Use case ends.

### A3: El taller ya no tiene inscripción abierta

**Trigger:** El taller ya no tiene inscripción abierta al confirmar: pasó su fecha límite de inscripción o sus inscripciones ya fueron cerradas (step 4)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que la inscripción del taller ya está cerrada.
2. Use case ends.

### A4: El taller cambió durante la confirmación

**Trigger:** El taller cambió entre la elección y la confirmación y el cierre no puede decidirse sobre datos actualizados (step 4)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que el taller cambió y el cierre no quedó hecho.
2. Use case ends.

## Postconditions

### Success Postconditions

- El taller queda con inscripción cerrada y ya no admite nuevas inscripciones.
- Las inscripciones vigentes del taller se conservan sin cambios.
- El cupo del taller no se modifica.

### Failure Postconditions

- Ningún taller cambia de estado.
- Las inscripciones existentes no se modifican.

## Business Rules

### BR-001: Solo talleres con inscripción abierta

Solo se pueden cerrar los talleres que tienen inscripción abierta: la fecha actual es menor o igual a su fecha límite de inscripción y el bedel no lo cerró manualmente. Un taller cuya fecha límite de inscripción ya pasó está con inscripción cerrada y no se puede cerrar.

### BR-002: Efecto del cierre

Al cerrar las inscripciones, el taller queda con inscripción cerrada y deja de admitir nuevas inscripciones, por lo que tampoco se ofrece para inscribir participantes.

### BR-003: Conservación de inscripciones y cupo

Cerrar las inscripciones de un taller no cancela ni modifica las inscripciones existentes. Las inscripciones vigentes siguen vigentes y el cupo del taller no cambia.
