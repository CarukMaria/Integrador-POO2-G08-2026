package edu.unam.talleres.modelo;

public class TallerException extends RuntimeException {

    public TallerException(String message) {
        super(message);
    }

    public TallerException(String message, Throwable cause) {
        super(message, cause);
    }
}
