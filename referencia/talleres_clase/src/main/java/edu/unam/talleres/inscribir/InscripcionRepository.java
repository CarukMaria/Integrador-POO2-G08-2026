package edu.unam.talleres.inscribir;

import java.util.List;

import edu.unam.talleres.alta.Taller;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InscripcionRepository extends JpaRepository<Inscripcion, Long> {

    long countByTallerAndEstado(Taller taller, String estado);

    boolean existsByTallerAndDocumentoAndEstado(Taller taller, String documento, String estado);

    List<Inscripcion> findByTallerAndEstadoOrderByIdAsc(Taller taller, String estado);

    List<Inscripcion> findByEstadoOrderByIdAsc(String estado);
}
