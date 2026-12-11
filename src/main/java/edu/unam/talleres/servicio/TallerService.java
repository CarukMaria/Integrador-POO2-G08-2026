package edu.unam.talleres.servicio;

import java.time.LocalDate;

import edu.unam.talleres.modelo.Taller;
import edu.unam.talleres.repositorio.TallerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TallerService {

    private final TallerRepository talleres;

    public TallerService(TallerRepository talleres) {
        this.talleres = talleres;
    }

    @Transactional
    public void darDeAlta(String nombre, LocalDate fecha, int cupo) {
        talleres.save(new Taller(nombre, fecha, cupo));
    }
}
