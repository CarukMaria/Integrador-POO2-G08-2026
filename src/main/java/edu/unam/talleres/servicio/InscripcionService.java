package edu.unam.talleres.servicio;

import java.util.List;

import edu.unam.talleres.dto.TallerOpcion;
import edu.unam.talleres.modelo.InscripcionException;
import edu.unam.talleres.repositorio.TallerRepository;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InscripcionService {

    private final TallerRepository talleres;
    private final InscripcionTransaccionalService transaccional;

    public InscripcionService(TallerRepository talleres, InscripcionTransaccionalService transaccional) {
        this.talleres = talleres;
        this.transaccional = transaccional;
    }

    @Transactional(readOnly = true)
    public List<TallerOpcion> talleres() {
        return talleres.findAllByOrderByIdAsc().stream()
                .map(taller -> new TallerOpcion(taller.getId(), taller.getNombre()))
                .toList();
    }

    public void inscribir(Long tallerId, String nombre, String documento) {
        try {
            transaccional.inscribir(tallerId, nombre, documento);
        } catch (ObjectOptimisticLockingFailureException ex) {
            // UC-002 A4: el taller cambió durante la confirmación.
            throw new InscripcionException("El taller cambió y la inscripción no quedó hecha.", ex);
        }
    }
}
