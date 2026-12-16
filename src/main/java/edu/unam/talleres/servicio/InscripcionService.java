package edu.unam.talleres.servicio;

import java.time.Clock;
import java.time.LocalDate;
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
    private final Clock clock;

    public InscripcionService(TallerRepository talleres, InscripcionTransaccionalService transaccional, Clock clock) {
        this.talleres = talleres;
        this.transaccional = transaccional;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TallerOpcion> talleres() {
        LocalDate fechaActual = LocalDate.now(clock);
        return talleres.findAllByOrderByIdAsc().stream()
                .filter(taller -> taller.inscripcionAbierta(fechaActual))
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
