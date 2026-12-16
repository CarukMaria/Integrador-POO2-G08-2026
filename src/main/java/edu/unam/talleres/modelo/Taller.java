package edu.unam.talleres.modelo;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Version;

@Entity
public class Taller {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "taller_seq")
    @SequenceGenerator(name = "taller_seq", sequenceName = "taller_seq", allocationSize = 1)
    private Long id;

    @Column(length = 100, nullable = false)
    private String nombre;

    @Column(nullable = false)
    private LocalDate fechaInicio;

    @Column(nullable = false)
    private LocalDate fechaLimiteInscripcion;

    @Column(nullable = false)
    private LocalDate fechaAlta;

    private int cupo;

    @Column(nullable = false)
    private boolean inscripcionesCerradas;

    @Version
    private long version;

    protected Taller() {
    }

    // UC-001 BR-003: debe cumplirse fecha de alta < fecha límite de inscripción <= fecha de inicio del taller.
    public Taller(String nombre, LocalDate fechaInicio, LocalDate fechaLimiteInscripcion, LocalDate fechaAlta, int cupo) {
        // UC-001 BR-001: el nombre, la fecha de inicio del taller, la fecha límite de inscripción y el cupo son obligatorios.
        if (nombre == null || nombre.isBlank()) {
            throw new TallerException("El nombre es obligatorio.");
        }
        if (fechaInicio == null) {
            throw new TallerException("La fecha de inicio del taller es obligatoria.");
        }
        if (fechaLimiteInscripcion == null) {
            throw new TallerException("La fecha límite de inscripción es obligatoria.");
        }
        if (fechaAlta == null) {
            throw new TallerException("La fecha de alta es obligatoria.");
        }
        if (!fechaAlta.isBefore(fechaLimiteInscripcion) || fechaLimiteInscripcion.isAfter(fechaInicio)) {
            throw new TallerException("Las fechas no cumplen el orden requerido.");
        }
        // UC-001 BR-004: el cupo es un entero mayor que cero y menor o igual a cien.
        if (cupo < 1 || cupo > 100) {
            throw new TallerException("El cupo debe ser un número entero mayor que cero y menor o igual a cien.");
        }
        this.nombre = nombre.strip();
        this.fechaInicio = fechaInicio;
        this.fechaLimiteInscripcion = fechaLimiteInscripcion;
        this.fechaAlta = fechaAlta;
        this.cupo = cupo;
        // UC-005 BR-001: el taller nace con inscripción abierta.
        this.inscripcionesCerradas = false;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public LocalDate getFechaLimiteInscripcion() {
        return fechaLimiteInscripcion;
    }

    public LocalDate getFechaAlta() {
        return fechaAlta;
    }

    public int getCupo() {
        return cupo;
    }

    public boolean isInscripcionesCerradas() {
        return inscripcionesCerradas;
    }

    public boolean getInscripcionesCerradas() {
        return inscripcionesCerradas;
    }

    // UC-002 BR-002: solo se ofrecen talleres con inscripción abierta hasta la fecha límite, inclusive.
    // UC-005 BR-001: tampoco está abierto si el bedel cerró manualmente sus inscripciones.
    public boolean inscripcionAbierta(LocalDate fechaActual) {
        return !inscripcionesCerradas && !fechaActual.isAfter(fechaLimiteInscripcion);
    }

    public void cerrarInscripciones(LocalDate fechaActual) {
        // UC-005 BR-001: solo se pueden cerrar los talleres que tienen inscripción abierta.
        if (!inscripcionAbierta(fechaActual)) {
            throw new TallerException("La inscripción del taller ya está cerrada.");
        }
        // UC-005 BR-002: al cerrar las inscripciones, el taller deja de admitir nuevas inscripciones.
        this.inscripcionesCerradas = true;
        // UC-005 BR-003: el cierre no cancela ni modifica las inscripciones existentes ni el cupo.
    }

    public Inscripcion inscribir(String nombre, String documento, long vigentes, boolean duplicado, LocalDate fechaActual) {
        // UC-002 BR-002: la inscripción se permite hasta la fecha límite de inscripción, inclusive.
        if (!inscripcionAbierta(fechaActual)) {
            throw new InscripcionException("La inscripción del taller ya cerró.");
        }
        // UC-002 BR-003: no se inscribe si las inscripciones vigentes ya cubren el cupo.
        if (vigentes >= this.cupo) {
            throw new InscripcionException("El taller ya no tiene lugar.");
        }
        // UC-002 BR-004: la misma persona no queda dos veces vigente en el mismo taller.
        if (duplicado) {
            throw new InscripcionException("La persona ya está inscripta en el taller.");
        }
        return new Inscripcion(this, nombre, documento);
    }
}
