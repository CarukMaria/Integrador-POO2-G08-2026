package edu.unam.talleres.repositorio;

import java.util.List;

import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.Inscripcion;
import edu.unam.talleres.modelo.Taller;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InscripcionRepository extends JpaRepository<Inscripcion, Long> {

    long countByTallerAndEstado(Taller taller, EstadoInscripcion estado);

    boolean existsByTallerAndDocumentoAndEstado(Taller taller, String documento, EstadoInscripcion estado);

    List<Inscripcion> findByTallerAndEstadoOrderByIdAsc(Taller taller, EstadoInscripcion estado);

    List<Inscripcion> findByEstadoOrderByIdAsc(EstadoInscripcion estado);
}
