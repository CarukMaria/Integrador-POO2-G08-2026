package edu.unam.talleres.servicio;

import java.time.Clock;
import java.time.LocalDate;

import edu.unam.talleres.modelo.Taller;
import edu.unam.talleres.modelo.TallerException;
import edu.unam.talleres.repositorio.TallerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CierreTransaccionalService {

    private final TallerRepository talleres;
    private final Clock clock;

    CierreTransaccionalService(TallerRepository talleres, Clock clock) {
        this.talleres = talleres;
        this.clock = clock;
    }

    @Transactional
    public void cerrar(Long tallerId) {
        // UC-005 BR-001: el taller es obligatorio y debe existir para poder cerrar sus inscripciones.
        if (tallerId == null) {
            throw new TallerException("El taller es obligatorio.");
        }
        Taller taller = talleres.buscarParaInscribir(tallerId)
                .orElseThrow(() -> new TallerException("El taller elegido no es válido."));
        LocalDate fechaActual = LocalDate.now(clock);
        taller.cerrarInscripciones(fechaActual);
        talleres.save(taller);
    }
}
