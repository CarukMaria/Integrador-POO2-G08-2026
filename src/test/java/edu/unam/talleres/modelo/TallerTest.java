package edu.unam.talleres.modelo;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class TallerTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 16);

    private static final LocalDate INICIO = HOY.plusDays(7);

    private static final LocalDate LIMITE = HOY.plusDays(5);

    private static Taller taller(int cupo) {
        return new Taller("Taller", INICIO, LIMITE, HOY, cupo);
    }

    @Test
    void rechazaNombreNulo() {
        assertThrows(TallerException.class, () -> new Taller(null, INICIO, LIMITE, HOY, 10));
    }

    @Test
    void rechazaNombreEnBlanco() {
        assertThrows(TallerException.class, () -> new Taller("   ", INICIO, LIMITE, HOY, 10));
    }

    @Test
    void quitaEspaciosDelNombre() {
        Taller taller = new Taller("  Taller de prueba  ", INICIO, LIMITE, HOY, 10);

        assertEquals("Taller de prueba", taller.getNombre());
    }

    @Test
    void rechazaFechaDeInicioNula() {
        assertThrows(TallerException.class, () -> new Taller("Taller", null, LIMITE, HOY, 10));
    }

    @Test
    void rechazaFechaLimiteDeInscripcionNula() {
        assertThrows(TallerException.class, () -> new Taller("Taller", INICIO, null, HOY, 10));
    }

    @Test
    void rechazaFechaDeAltaNula() {
        assertThrows(TallerException.class, () -> new Taller("Taller", INICIO, LIMITE, null, 10));
    }

    @Test
    void rechazaFechaLimiteIgualAFechaDeAlta() {
        TallerException excepcion = assertThrows(TallerException.class,
                () -> new Taller("Taller", INICIO, HOY, HOY, 10));

        assertEquals("Las fechas no cumplen el orden requerido.", excepcion.getMessage());
    }

    @Test
    void rechazaFechaLimiteAnteriorAFechaDeAlta() {
        assertThrows(TallerException.class,
                () -> new Taller("Taller", INICIO, HOY.minusDays(1), HOY, 10));
    }

    @Test
    void rechazaFechaLimitePosteriorAFechaDeInicio() {
        assertThrows(TallerException.class,
                () -> new Taller("Taller", INICIO, INICIO.plusDays(1), HOY, 10));
    }

    @Test
    void aceptaFechaLimiteIgualAFechaDeInicio() {
        assertDoesNotThrow(() -> new Taller("Taller", INICIO, INICIO, HOY, 10));
    }

    @Test
    void aceptaCupoMinimo() {
        assertDoesNotThrow(() -> taller(1));
    }

    @Test
    void aceptaCupoMaximo() {
        assertDoesNotThrow(() -> taller(100));
    }

    @Test
    void rechazaCupoCero() {
        assertThrows(TallerException.class, () -> taller(0));
    }

    @Test
    void rechazaCupoNegativo() {
        assertThrows(TallerException.class, () -> taller(-1));
    }

    @Test
    void rechazaCupoMayorACien() {
        assertThrows(TallerException.class, () -> taller(101));
    }

    @Test
    void inscribeCuandoHayLugar() {
        Taller taller = taller(2);

        Inscripcion inscripcion = taller.inscribir("  Ana Perez  ", "  12345678  ", 0, false, HOY);

        assertEquals(taller, inscripcion.getTaller());
        assertEquals("Ana Perez", inscripcion.getNombre());
        assertEquals("12345678", inscripcion.getDocumento());
    }

    @Test
    void permiteInscribirConUnLugarLibre() {
        assertDoesNotThrow(() -> taller(2).inscribir("Ana", "12345678", 1, false, HOY));
    }

    @Test
    void permiteInscribirEnLaFechaLimite() {
        Taller taller = taller(2);

        assertDoesNotThrow(() -> taller.inscribir("Ana", "12345678", 0, false, LIMITE));
    }

    @Test
    void rechazaInscripcionCuandoCerroLaInscripcion() {
        Taller taller = taller(2);

        InscripcionException excepcion = assertThrows(InscripcionException.class,
                () -> taller.inscribir("Ana", "12345678", 0, false, LIMITE.plusDays(1)));

        assertEquals("La inscripción del taller ya cerró.", excepcion.getMessage());
        assertFalse(taller.inscripcionAbierta(LIMITE.plusDays(1)));
    }

    @Test
    void rechazaInscripcionConCupoCompleto() {
        Taller taller = taller(1);

        assertThrows(InscripcionException.class,
                () -> taller.inscribir("Ana", "12345678", 1, false, HOY));
    }

    @Test
    void rechazaInscripcionDuplicada() {
        Taller taller = taller(5);

        assertThrows(InscripcionException.class,
                () -> taller.inscribir("Ana", "12345678", 0, true, HOY));
    }

    @Test
    void priorizaCupoCompletoSobreDuplicado() {
        Taller taller = taller(1);

        InscripcionException excepcion = assertThrows(InscripcionException.class,
                () -> taller.inscribir("Ana", "12345678", 1, true, HOY));

        assertTrue(excepcion.getMessage().contains("lugar"));
    }

    @Test
    void cerrarInscripcionesCierraUnTallerAbierto() {
        Taller taller = taller(10);
        assertTrue(taller.inscripcionAbierta(HOY));
        assertFalse(taller.isInscripcionesCerradas());

        taller.cerrarInscripciones(HOY);

        assertTrue(taller.isInscripcionesCerradas());
        assertFalse(taller.inscripcionAbierta(HOY));
    }

    @Test
    void rechazaCerrarUnTallerYaCerrado() {
        Taller taller = taller(10);
        taller.cerrarInscripciones(HOY);

        TallerException excepcion = assertThrows(TallerException.class,
                () -> taller.cerrarInscripciones(HOY));

        assertEquals("La inscripción del taller ya está cerrada.", excepcion.getMessage());
    }

    @Test
    void rechazaInscripcionCuandoSeCerroManualmenteAntesDeLaFechaLimite() {
        Taller taller = taller(10);
        taller.cerrarInscripciones(HOY);

        InscripcionException excepcion = assertThrows(InscripcionException.class,
                () -> taller.inscribir("Ana", "12345678", 0, false, HOY));

        assertEquals("La inscripción del taller ya cerró.", excepcion.getMessage());
    }
}
