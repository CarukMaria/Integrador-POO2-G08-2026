package edu.unam.talleres.inscribir;

import java.util.List;

import edu.unam.talleres.alta.Taller;
import edu.unam.talleres.alta.TallerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InscripcionService {

    private final TallerRepository talleres;

    private final InscripcionRepository inscripciones;

    public InscripcionService(TallerRepository talleres, InscripcionRepository inscripciones) {
        this.talleres = talleres;
        this.inscripciones = inscripciones;
    }

    @Transactional(readOnly = true)
    public List<TallerOpcion> talleres() {
        return talleres.findAllByOrderByIdAsc().stream()
                .map(taller -> new TallerOpcion(taller.getId(), taller.getNombre()))
                .toList();
    }

    @Transactional
    public void inscribir(Long tallerId, String nombre, String documento) {
        // UC-002 BR-001: el taller es obligatorio.
        if (tallerId == null) {
            throw new InscripcionException("El taller es obligatorio.");
        }
        Taller taller = talleres.buscarParaInscribir(tallerId)
                .orElseThrow(() -> new InscripcionException("El taller elegido no es válido."));
        String documentoLimpio = documento == null ? "" : documento.strip();
        long vigentes = inscripciones.countByTallerAndEstado(taller, Inscripcion.VIGENTE);
        boolean duplicado = !documentoLimpio.isEmpty() && inscripciones
                .existsByTallerAndDocumentoAndEstado(taller, documentoLimpio, Inscripcion.VIGENTE);
        inscripciones.save(taller.inscribir(nombre, documentoLimpio, vigentes, duplicado));
    }
}
