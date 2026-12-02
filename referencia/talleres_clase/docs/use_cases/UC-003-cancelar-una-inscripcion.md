# Use Case: Cancelar una inscripción

## Overview

**Use Case ID:** UC-003  
**Use Case Name:** Cancelar una inscripción  
**Primary Actor:** Bedel  
**Goal:** Cancelar una inscripción vigente para que el lugar vuelva al cupo  
**Trigger:** Un participante pide que se cancele su inscripción  
**Status:** Approved  

**Requirements:** [FR-003, NFR-001, NFR-002, C-001, C-002, C-003, C-004](../requirements.md)

## Preconditions

- Existe al menos una inscripción vigente dada de alta por UC-002.

## Main Success Scenario

1. El bedel solicita cancelar una inscripción.
2. El sistema muestra las inscripciones vigentes con su taller, nombre y documento.
3. El bedel elige la inscripción y confirma la cancelación.
4. El sistema deja la inscripción en estado cancelada y muestra la confirmación.

## Alternative Flows

### A1: La inscripción ya no está vigente

**Trigger:** La inscripción elegida ya no está vigente al confirmar (step 4)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que la inscripción ya no está vigente.
2. Use case ends.

### A2: El bedel abandona la cancelación

**Trigger:** El bedel decide no cancelar ninguna inscripción (step 3)  
**Flow:**

1. El sistema descarta la cancelación.
2. Use case ends.

## Postconditions

### Success Postconditions

- La inscripción queda en estado cancelada y se conserva como constancia.
- El taller tiene un lugar disponible más.

### Failure Postconditions

- Ninguna inscripción cambia de estado.
- Las inscripciones vigentes siguen vigentes.

## Business Rules

### BR-001: Solo vigentes

Solo una inscripción en estado vigente puede pasar a cancelada.

### BR-002: No se borra

La inscripción cancelada se conserva como constancia sin vigencia.

### BR-003: El lugar vuelve al cupo

Al cancelar, el lugar de la inscripción vuelve a estar disponible en el cupo del taller.
