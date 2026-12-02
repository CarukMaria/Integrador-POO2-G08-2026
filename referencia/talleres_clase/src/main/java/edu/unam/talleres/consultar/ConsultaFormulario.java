package edu.unam.talleres.consultar;

import java.util.List;

import edu.unam.talleres.inscribir.TallerOpcion;

public record ConsultaFormulario(List<TallerOpcion> talleres, String tallerId, String tallerNombre,
        List<InscriptoOpcion> inscriptos, boolean consultado) {
}
