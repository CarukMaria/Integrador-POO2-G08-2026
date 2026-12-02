# Use Case: Inscribir un participante

## Overview

**Use Case ID:** UC-002  
**Use Case Name:** Inscribir un participante  
**Primary Actor:** Bedel  
**Goal:** Inscribir a un participante en un taller para que quede como inscripto vigente  
**Trigger:** Un participante pide inscribirse en un taller de extensión  
**Status:** Approved  

**Requirements:** [FR-002, NFR-001, NFR-002, C-001, C-002, C-003, C-004](../requirements.md)

## Preconditions

- Existe al menos un taller abierto dado de alta por UC-001.

## Main Success Scenario

1. El bedel solicita inscribir un participante.
2. El sistema muestra los talleres abiertos.
3. El bedel elige el taller e ingresa el nombre y el documento del participante.
4. El bedel confirma la inscripción.
5. El sistema deja la inscripción en estado vigente y muestra la confirmación.

## Alternative Flows

### A1: Datos faltantes o inválidos

**Trigger:** Faltan datos o algún dato es inválido (step 3)  
**Flow:**

1. El sistema muestra un mensaje en español que indica qué dato falta o es inválido, sin perder los datos ingresados.
2. Use case continues at step 3.

### A2: Cupo completo

**Trigger:** Las inscripciones vigentes ya cubren el cupo del taller (step 5)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que el taller ya no tiene lugar.
2. Use case ends.

### A3: Documento ya inscripto

**Trigger:** El documento ya tiene una inscripción vigente en el taller (step 5)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que la persona ya está inscripta en el taller.
2. Use case ends.

### A4: El taller cambió durante la confirmación

**Trigger:** El taller cambió entre la elección y la confirmación y la inscripción no puede decidirse sobre datos actualizados (step 5)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que el taller cambió y la inscripción no quedó hecha.
2. Use case ends.

### A5: El bedel abandona la inscripción

**Trigger:** El bedel decide no inscribir al participante (step 3)  
**Flow:**

1. El sistema descarta los datos ingresados.
2. Use case ends.

## Postconditions

### Success Postconditions

- El participante queda como inscripto vigente en el taller elegido.
- El taller tiene un lugar disponible menos.

### Failure Postconditions

- No se crea ninguna inscripción.
- Las inscripciones vigentes existentes no se modifican.

## Business Rules

### BR-001: Datos obligatorios

El taller, el nombre y el documento son obligatorios para inscribir un participante.

### BR-002: Cupo

No se inscribe si las inscripciones vigentes ya cubren el cupo del taller.

### BR-003: Sin duplicados

La misma persona no queda dos veces vigente en el mismo taller. La persona se reconoce por el documento.

### BR-004: La inscripción nace vigente

Toda inscripción creada queda en estado vigente.
