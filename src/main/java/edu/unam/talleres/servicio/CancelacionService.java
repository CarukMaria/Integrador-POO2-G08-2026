package edu.unam.talleres.servicio;

import java.util.List;

import edu.unam.talleres.dto.InscripcionOpcion;
import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.InscripcionException;
import edu.unam.talleres.repositorio.InscripcionRepository;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CancelacionService {

    private final InscripcionRepository inscripciones;
    private final CancelacionTransaccionalService transaccional;

    public CancelacionService(InscripcionRepository inscripciones, CancelacionTransaccionalService transaccional) {
        this.inscripciones = inscripciones;
        this.transaccional = transaccional;
    }

    @Transactional(readOnly = true)
    public List<InscripcionOpcion> vigentes() {
        return inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.VIGENTE).stream()
                .map(inscripcion -> new InscripcionOpcion(inscripcion.getId(),
                        inscripcion.getTaller().getNombre(), inscripcion.getNombre(),
                        inscripcion.getDocumento()))
                .toList();
    }

    public void cancelar(Long inscripcionId) {
        try {
            transaccional.cancelar(inscripcionId);
        } catch (ObjectOptimisticLockingFailureException ex) {
            // UC-003 A1: la inscripción ya no está vigente al confirmar.
            throw new InscripcionException("La inscripción ya no está vigente.", ex);
        }
    }
}
