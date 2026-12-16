package edu.unam.talleres.dto;

import java.util.List;

public record FormularioInscripcion(List<TallerOpcion> talleres, String tallerId, String nombre,
        String documento, String error, String mensaje) {

    public boolean sinTalleres() {
        return talleres.isEmpty();
    }
}
