package edu.unam.talleres.servicio;

import java.time.Clock;
import java.time.LocalDate;

import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.InscripcionException;
import edu.unam.talleres.modelo.Taller;
import edu.unam.talleres.repositorio.InscripcionRepository;
import edu.unam.talleres.repositorio.TallerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InscripcionTransaccionalService {

    private final TallerRepository talleres;
    private final InscripcionRepository inscripciones;
    private final Clock clock;

    InscripcionTransaccionalService(TallerRepository talleres, InscripcionRepository inscripciones, Clock clock) {
        this.talleres = talleres;
        this.inscripciones = inscripciones;
        this.clock = clock;
    }

    @Transactional
    public void inscribir(Long tallerId, String nombre, String documento) {
        // UC-002 BR-001: el taller es obligatorio.
        if (tallerId == null) {
            throw new InscripcionException("El taller es obligatorio.");
        }
        Taller taller = talleres.buscarParaInscribir(tallerId)
                .orElseThrow(() -> new InscripcionException("El taller elegido no es válido."));
        String documentoLimpio = documento == null ? "" : documento.strip();
        long vigentes = inscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE);
        boolean duplicado = !documentoLimpio.isEmpty() && inscripciones
                .existsByTallerAndDocumentoAndEstado(taller, documentoLimpio, EstadoInscripcion.VIGENTE);
        LocalDate fechaActual = LocalDate.now(clock);
        inscripciones.save(taller.inscribir(nombre, documentoLimpio, vigentes, duplicado, fechaActual));
    }
}
