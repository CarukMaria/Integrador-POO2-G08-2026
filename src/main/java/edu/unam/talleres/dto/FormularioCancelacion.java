package edu.unam.talleres.dto;

import java.util.List;

public record FormularioCancelacion(List<InscripcionOpcion> inscripciones, String inscripcionId,
        String error, String mensaje) {
}
