# Use Case: Dar de alta un taller

## Overview

**Use Case ID:** UC-001  
**Use Case Name:** Dar de alta un taller  
**Primary Actor:** Bedel  
**Goal:** Dar de alta un taller con su fecha límite de inscripción para que pueda recibir inscripciones  
**Trigger:** El bedel decide ofrecer un nuevo taller de extensión  
**Status:** Approved  

**Requirements:** [FR-001, NFR-001, NFR-002, C-001, C-002, C-003, C-004](../requirements.md)

## Preconditions

_Ninguna — el bedel puede dar de alta un taller en cualquier momento._

## Main Success Scenario

1. El bedel solicita dar de alta un taller.
2. El sistema muestra el formulario de alta con nombre, fecha de inicio del taller, fecha límite de inscripción y cupo.
3. El bedel ingresa el nombre, la fecha de inicio del taller, la fecha límite de inscripción y el cupo.
4. El bedel confirma el alta.
5. El sistema toma la fecha actual como fecha de alta y comprueba que la fecha de alta sea anterior a la fecha límite de inscripción y que la fecha límite de inscripción no sea posterior a la fecha de inicio del taller.
6. El sistema da de alta el taller con inscripción abierta y muestra la confirmación.

## Alternative Flows

### A1: Datos faltantes o inválidos

**Trigger:** Faltan datos o algún dato es inválido (step 3)  
**Flow:**

1. El sistema muestra un mensaje en español que indica qué dato falta o es inválido, sin perder los datos ingresados.
2. Use case continues at step 3.

### A2: Fechas fuera de orden

**Trigger:** La fecha límite de inscripción no es posterior a la fecha de alta o es posterior a la fecha de inicio del taller (step 5)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que las fechas no cumplen el orden requerido, sin perder los datos ingresados.
2. Use case continues at step 3.

### A3: El bedel abandona el alta

**Trigger:** El bedel decide no dar de alta el taller (step 3)  
**Flow:**

1. El sistema descarta los datos ingresados.
2. Use case ends.

## Postconditions

### Success Postconditions

- El taller queda dado de alta con su nombre, fecha de inicio del taller, fecha límite de inscripción y cupo.
- El taller queda con inscripción abierta y puede recibir inscripciones hasta la fecha límite de inscripción, inclusive.

### Failure Postconditions

- No se crea ningún taller.
- Los talleres ya existentes no se modifican.

## Business Rules

### BR-001: Datos obligatorios

El nombre, la fecha de inicio del taller, la fecha límite de inscripción y el cupo son obligatorios para dar de alta un taller. El nombre admite hasta cien caracteres. Las fechas se ingresan con formato dd/mm/aaaa.

### BR-002: Fecha de alta

La fecha de alta es la fecha actual al momento de confirmar el alta; no la ingresa el bedel.

### BR-003: Orden de las fechas

Debe cumplirse fecha de alta < fecha límite de inscripción <= fecha de inicio del taller. Por lo tanto, la fecha límite de inscripción es posterior a la fecha de alta y no posterior a la fecha de inicio del taller.

### BR-004: Cupo

El cupo es un número entero mayor que cero y menor o igual a cien.

### BR-005: El taller nace con inscripción abierta

Todo taller dado de alta queda con inscripción abierta porque su fecha límite de inscripción es posterior a la fecha de alta y el bedel no lo cerró manualmente, y puede recibir inscripciones hasta esa fecha, inclusive.
