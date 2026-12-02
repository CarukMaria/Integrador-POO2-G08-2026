# Use Case: Consultar inscriptos

## Overview

**Use Case ID:** UC-004  
**Use Case Name:** Consultar inscriptos  
**Primary Actor:** Bedel  
**Goal:** Consultar los inscriptos vigentes de un taller para saber quién sigue inscripto  
**Trigger:** El bedel necesita saber quién sigue inscripto en un taller  
**Status:** Approved  

**Requirements:** [FR-004, NFR-001, NFR-002, C-001, C-002, C-003, C-004](../requirements.md)

## Preconditions

- Existe al menos un taller dado de alta por UC-001.

## Main Success Scenario

1. El bedel solicita consultar los inscriptos.
2. El sistema muestra los talleres.
3. El bedel elige el taller.
4. El sistema muestra los inscriptos vigentes del taller con su nombre y documento.

## Alternative Flows

### A1: Taller sin inscriptos vigentes

**Trigger:** El taller no tiene inscripciones vigentes (step 4)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que el taller no tiene inscriptos vigentes.
2. Use case ends.

### A2: El bedel abandona la consulta

**Trigger:** El bedel decide no consultar ningún taller (step 3)  
**Flow:**

1. El sistema descarta la consulta.
2. Use case ends.

## Postconditions

### Success Postconditions

- El bedel conoce los inscriptos vigentes del taller elegido.

### Failure Postconditions

- No se crea, modifica ni elimina ningún dato.

## Business Rules

### BR-001: Solo vigentes

La consulta muestra únicamente las inscripciones en estado vigente. Las canceladas no aparecen.

### BR-002: Datos mostrados

De cada inscripto vigente se muestran el nombre y el documento.
