package edu.unam.talleres.servicio;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import edu.unam.talleres.dto.TallerOpcion;
import edu.unam.talleres.modelo.TallerException;
import edu.unam.talleres.repositorio.TallerRepository;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CierreService {

    private final TallerRepository talleres;
    private final CierreTransaccionalService transaccional;
    private final Clock clock;

    public CierreService(TallerRepository talleres, CierreTransaccionalService transaccional, Clock clock) {
        this.talleres = talleres;
        this.transaccional = transaccional;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TallerOpcion> talleres() {
        LocalDate fechaActual = LocalDate.now(clock);
        return talleres.findAllByOrderByIdAsc().stream()
                // UC-005 BR-001: solo se ofrecen los talleres que tienen inscripción abierta.
                .filter(taller -> taller.inscripcionAbierta(fechaActual))
                .map(taller -> new TallerOpcion(taller.getId(), taller.getNombre()))
                .toList();
    }

    public void cerrar(Long tallerId) {
        try {
            transaccional.cerrar(tallerId);
        } catch (ObjectOptimisticLockingFailureException ex) {
            // UC-005 A4: el taller cambió durante la confirmación.
            throw new TallerException("El taller cambió y el cierre no quedó hecho.", ex);
        }
    }
}
