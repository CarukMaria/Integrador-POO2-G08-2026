package edu.unam.talleres.servicio;

import java.util.List;
import java.util.Optional;

import edu.unam.talleres.dto.InscriptoOpcion;
import edu.unam.talleres.dto.TallerOpcion;
import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.repositorio.InscripcionRepository;
import edu.unam.talleres.repositorio.TallerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultaService {

    private final TallerRepository talleres;

    private final InscripcionRepository inscripciones;

    public ConsultaService(TallerRepository talleres, InscripcionRepository inscripciones) {
        this.talleres = talleres;
        this.inscripciones = inscripciones;
    }

    @Transactional(readOnly = true)
    public List<TallerOpcion> talleres() {
        return talleres.findAllByOrderByIdAsc().stream()
                .map(taller -> new TallerOpcion(taller.getId(), taller.getNombre()))
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<ConsultaResultado> consulta(Long tallerId) {
        return talleres.findById(tallerId).map(taller -> new ConsultaResultado(taller.getNombre(),
                // UC-004 BR-001: la consulta muestra únicamente las inscripciones en estado vigente.
                inscripciones.findByTallerAndEstadoOrderByIdAsc(taller, EstadoInscripcion.VIGENTE).stream()
                        // UC-004 BR-002: de cada inscripto se muestran el nombre y el documento.
                        .map(inscripcion -> new InscriptoOpcion(inscripcion.getNombre(),
                                inscripcion.getDocumento()))
                        .toList()));
    }

    public record ConsultaResultado(String tallerNombre, List<InscriptoOpcion> inscriptos) {
    }
}
