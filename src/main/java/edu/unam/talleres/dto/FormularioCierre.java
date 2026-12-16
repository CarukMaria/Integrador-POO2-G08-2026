package edu.unam.talleres.dto;

import java.util.List;

public record FormularioCierre(List<TallerOpcion> talleres, String tallerId, String error, String mensaje) {

    public boolean sinTalleres() {
        return talleres.isEmpty();
    }
}
