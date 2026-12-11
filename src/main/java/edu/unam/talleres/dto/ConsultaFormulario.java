package edu.unam.talleres.dto;

import java.util.List;

public record ConsultaFormulario(List<TallerOpcion> talleres, String tallerId, String tallerNombre,
        List<InscriptoOpcion> inscriptos, boolean consultado) {
}
