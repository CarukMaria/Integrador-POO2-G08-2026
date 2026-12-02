package edu.unam.talleres.alta;

public record FormularioAltaTaller(String nombre, String fecha, String cupo, String error, String mensaje) {

    public static FormularioAltaTaller vacio() {
        return new FormularioAltaTaller("", "", "", null, null);
    }

    public static FormularioAltaTaller conError(String nombre, String fecha, String cupo, String error) {
        return new FormularioAltaTaller(nombre, fecha, cupo, error, null);
    }
}
