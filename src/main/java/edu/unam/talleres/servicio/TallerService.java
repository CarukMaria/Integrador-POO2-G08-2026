package edu.unam.talleres.servicio;

import java.time.Clock;
import java.time.LocalDate;

import edu.unam.talleres.modelo.Taller;
import edu.unam.talleres.repositorio.TallerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TallerService {

    private final TallerRepository talleres;
    private final Clock clock;

    public TallerService(TallerRepository talleres, Clock clock) {
        this.talleres = talleres;
        this.clock = clock;
    }

    @Transactional
    public void darDeAlta(String nombre, LocalDate fechaInicio, LocalDate fechaLimiteInscripcion, int cupo) {
        // UC-001 BR-002: la fecha de alta es la fecha actual provista por el Clock inyectado.
        LocalDate fechaAlta = LocalDate.now(clock);
        talleres.save(new Taller(nombre, fechaInicio, fechaLimiteInscripcion, fechaAlta, cupo));
    }
}
