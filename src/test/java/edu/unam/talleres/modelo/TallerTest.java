package edu.unam.talleres.modelo;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class TallerTest {

    private static LocalDate manana() {
        return LocalDate.now().plusDays(1);
    }

    @Test
    void rechazaNombreNulo() {
        assertThrows(TallerException.class, () -> new Taller(null, manana(), 10));
    }

    @Test
    void rechazaNombreEnBlanco() {
        assertThrows(TallerException.class, () -> new Taller("   ", manana(), 10));
    }

    @Test
    void quitaEspaciosDelNombre() {
        Taller taller = new Taller("  Taller de prueba  ", manana(), 10);

        assertEquals("Taller de prueba", taller.getNombre());
    }

    @Test
    void rechazaFechaNula() {
        assertThrows(TallerException.class, () -> new Taller("Taller", null, 10));
    }

    @Test
    void rechazaFechaDeHoy() {
        assertThrows(TallerException.class, () -> new Taller("Taller", LocalDate.now(), 10));
    }

    @Test
    void rechazaFechaPasada() {
        assertThrows(TallerException.class, () -> new Taller("Taller", LocalDate.now().minusDays(1), 10));
    }

    @Test
    void aceptaFechaFutura() {
        assertDoesNotThrow(() -> new Taller("Taller", manana(), 10));
    }

    @Test
    void aceptaCupoMinimo() {
        assertDoesNotThrow(() -> new Taller("Taller", manana(), 1));
    }

    @Test
    void aceptaCupoMaximo() {
        assertDoesNotThrow(() -> new Taller("Taller", manana(), 100));
    }

    @Test
    void rechazaCupoCero() {
        assertThrows(TallerException.class, () -> new Taller("Taller", manana(), 0));
    }

    @Test
    void rechazaCupoNegativo() {
        assertThrows(TallerException.class, () -> new Taller("Taller", manana(), -1));
    }

    @Test
    void rechazaCupoMayorACien() {
        assertThrows(TallerException.class, () -> new Taller("Taller", manana(), 101));
    }

    @Test
    void inscribeCuandoHayLugar() {
        Taller taller = new Taller("Taller", manana(), 2);

        Inscripcion inscripcion = taller.inscribir("  Ana Perez  ", "  12345678  ", 0, false);

        assertEquals(taller, inscripcion.getTaller());
        assertEquals("Ana Perez", inscripcion.getNombre());
        assertEquals("12345678", inscripcion.getDocumento());
    }

    @Test
    void permiteInscribirConUnLugarLibre() {
        Taller taller = new Taller("Taller", manana(), 2);

        assertDoesNotThrow(() -> taller.inscribir("Ana", "12345678", 1, false));
    }

    @Test
    void rechazaInscripcionConCupoCompleto() {
        Taller taller = new Taller("Taller", manana(), 1);

        assertThrows(InscripcionException.class, () -> taller.inscribir("Ana", "12345678", 1, false));
    }

    @Test
    void rechazaInscripcionDuplicada() {
        Taller taller = new Taller("Taller", manana(), 5);

        assertThrows(InscripcionException.class, () -> taller.inscribir("Ana", "12345678", 0, true));
    }

    @Test
    void priorizaCupoCompletoSobreDuplicado() {
        Taller taller = new Taller("Taller", manana(), 1);

        InscripcionException excepcion = assertThrows(InscripcionException.class,
                () -> taller.inscribir("Ana", "12345678", 1, true));

        assertTrue(excepcion.getMessage().contains("lugar"));
    }
}
