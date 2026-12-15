package edu.unam.talleres.servicio;

import java.util.List;

import edu.unam.talleres.dto.InscripcionOpcion;
import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.Inscripcion;
import edu.unam.talleres.modelo.InscripcionException;
import edu.unam.talleres.repositorio.InscripcionRepository;
import edu.unam.talleres.repositorio.TallerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CancelacionService {

    private final TallerRepository talleres;

    private final InscripcionRepository inscripciones;

    public CancelacionService(TallerRepository talleres, InscripcionRepository inscripciones) {
        this.talleres = talleres;
        this.inscripciones = inscripciones;
    }

    @Transactional(readOnly = true)
    public List<InscripcionOpcion> vigentes() {
        return inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.VIGENTE).stream()
                .map(inscripcion -> new InscripcionOpcion(inscripcion.getId(),
                        inscripcion.getTaller().getNombre(), inscripcion.getNombre(),
                        inscripcion.getDocumento()))
                .toList();
    }

    @Transactional
    public void cancelar(Long inscripcionId) {
        Inscripcion inscripcion = inscripcionId == null ? null
                : inscripciones.findById(inscripcionId).orElse(null);
        if (inscripcion == null) {
            throw new InscripcionException("La inscripción ya no está vigente.");
        }
        // La cancelación toca el taller en la misma transacción: si otro movimiento
        // lo cambió, la confirmación falla con bloqueo optimista (ADR-003).
        talleres.buscarParaInscribir(inscripcion.getTaller().getId());
        inscripcion.cancelar();
        inscripciones.save(inscripcion);
        // UC-003 BR-003: el lugar vuelve al cupo; la disponibilidad sale de contar
        // las vigentes, sin contador almacenado.
    }
}
