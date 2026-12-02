package edu.unam.talleres.inscribir;

import java.util.List;

public record FormularioInscripcion(List<TallerOpcion> talleres, String tallerId, String nombre,
        String documento, String error, String mensaje) {
}
