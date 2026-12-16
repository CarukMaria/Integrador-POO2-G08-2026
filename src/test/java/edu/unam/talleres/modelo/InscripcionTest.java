package edu.unam.talleres.modelo;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class InscripcionTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 16);

    private static Taller taller() {
        return new Taller("Taller", HOY.plusDays(7), HOY.plusDays(5), HOY, 10);
    }

    @Test
    void rechazaTallerNulo() {
        assertThrows(InscripcionException.class, () -> new Inscripcion(null, "Ana", "12345678"));
    }

    @Test
    void rechazaNombreNulo() {
        assertThrows(InscripcionException.class, () -> new Inscripcion(taller(), null, "12345678"));
    }

    @Test
    void rechazaNombreEnBlanco() {
        assertThrows(InscripcionException.class, () -> new Inscripcion(taller(), "   ", "12345678"));
    }

    @Test
    void rechazaDocumentoNulo() {
        assertThrows(InscripcionException.class, () -> new Inscripcion(taller(), "Ana", null));
    }

    @Test
    void rechazaDocumentoEnBlanco() {
        assertThrows(InscripcionException.class, () -> new Inscripcion(taller(), "Ana", "   "));
    }

    // UC-002 BR-001: el nombre admite hasta cien caracteres y el documento hasta nueve.
    @Test
    void aceptaNombreDeCienCaracteresYDocumentoDeNueve() {
        assertDoesNotThrow(() -> new Inscripcion(taller(), "a".repeat(100), "123456789"));
    }

    @Test
    void rechazaNombreDeMasDeCienCaracteres() {
        assertThrows(InscripcionException.class, () -> new Inscripcion(taller(), "a".repeat(101), "12345678"));
    }

    @Test
    void rechazaDocumentoDeMasDeNueveCaracteres() {
        assertThrows(InscripcionException.class, () -> new Inscripcion(taller(), "Ana", "1234567890"));
    }

    @Test
    void guardaDatosSinEspacios() {
        Taller taller = taller();

        Inscripcion inscripcion = new Inscripcion(taller, "  Ana Perez  ", "  12345678  ");

        assertEquals(taller, inscripcion.getTaller());
        assertEquals("Ana Perez", inscripcion.getNombre());
        assertEquals("12345678", inscripcion.getDocumento());
    }

    @Test
    void naceVigenteYPuedeCancelarse() {
        Inscripcion inscripcion = new Inscripcion(taller(), "Ana", "12345678");

        assertDoesNotThrow(inscripcion::cancelar);
    }

    @Test
    void noSePuedeCancelarDosVeces() {
        Inscripcion inscripcion = new Inscripcion(taller(), "Ana", "12345678");
        inscripcion.cancelar();

        assertThrows(InscripcionException.class, inscripcion::cancelar);
    }
}
