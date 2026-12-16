package edu.unam.talleres.modelo;

public class InscripcionException extends RuntimeException {

    public InscripcionException(String message) {
        super(message);
    }

    public InscripcionException(String message, Throwable cause) {
        super(message, cause);
    }
}
