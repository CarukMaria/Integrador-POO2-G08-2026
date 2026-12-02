package edu.unam.talleres.alta;

import java.time.LocalDate;

import edu.unam.talleres.inscribir.Inscripcion;
import edu.unam.talleres.inscribir.InscripcionException;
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

    private LocalDate fecha;

    private int cupo;

    @Version
    private long version;

    protected Taller() {
    }

    // UC-001 BR-003: el taller nace abierto; no existe otro estado.
    public Taller(String nombre, LocalDate fecha, int cupo) {
        // UC-001 BR-001: el nombre, la fecha y el cupo son obligatorios.
        if (nombre == null || nombre.isBlank()) {
            throw new TallerException("El nombre es obligatorio.");
        }
        if (fecha == null) {
            throw new TallerException("La fecha es obligatoria.");
        }
        if (!fecha.isAfter(LocalDate.now())) {
            throw new TallerException("La fecha debe ser posterior a la fecha actual.");
        }
        // UC-001 BR-002: el cupo es un entero mayor que cero y menor o igual a cien.
        if (cupo < 1 || cupo > 100) {
            throw new TallerException("El cupo debe ser un número entero mayor que cero y menor o igual a cien.");
        }
        this.nombre = nombre.strip();
        this.fecha = fecha;
        this.cupo = cupo;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public Inscripcion inscribir(String nombre, String documento, long vigentes, boolean duplicado) {
        // UC-002 BR-002: no se inscribe si las inscripciones vigentes ya cubren el cupo.
        if (vigentes >= this.cupo) {
            throw new InscripcionException("El taller ya no tiene lugar.");
        }
        // UC-002 BR-003: la misma persona no queda dos veces vigente en el mismo taller.
        if (duplicado) {
            throw new InscripcionException("La persona ya está inscripta en el taller.");
        }
        return new Inscripcion(this, nombre, documento);
    }
}
