package edu.unam.talleres.controlador;

import edu.unam.talleres.dto.FormularioInscripcion;
import edu.unam.talleres.modelo.InscripcionException;
import edu.unam.talleres.servicio.InscripcionService;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/inscripciones")
public class InscripcionController {

    private final InscripcionService inscripciones;

    public InscripcionController(InscripcionService inscripciones) {
        this.inscripciones = inscripciones;
    }

    @GetMapping("/nueva")
    public String formulario(Model model) {
        Object mensaje = model.getAttribute("mensaje");
        model.addAttribute("formulario", new FormularioInscripcion(inscripciones.talleres(), "", "", "",
                null, mensaje == null ? null : mensaje.toString()));
        return "inscribir/formulario";
    }

    @PostMapping
    public String confirmar(@RequestParam(required = false) String tallerId,
            @RequestParam String nombre, @RequestParam String documento,
            Model model, RedirectAttributes redirect) {
        try {
            inscripciones.inscribir(taller(tallerId), nombre, documento);
            redirect.addFlashAttribute("mensaje", "Participante inscripto.");
            return "redirect:/inscripciones/nueva";
        } catch (InscripcionException ex) {
            model.addAttribute("formulario", new FormularioInscripcion(inscripciones.talleres(),
                    tallerId == null ? "" : tallerId, nombre, documento, ex.getMessage(), null));
            return "inscribir/formulario";
        } catch (ObjectOptimisticLockingFailureException ex) {
            // UC-002 A4: el taller cambió durante la confirmación.
            model.addAttribute("formulario", new FormularioInscripcion(inscripciones.talleres(),
                    tallerId == null ? "" : tallerId, nombre, documento,
                    "El taller cambió y la inscripción no quedó hecha.", null));
            return "inscribir/formulario";
        }
    }

    private Long taller(String texto) {
        try {
            return Long.valueOf(texto.strip());
        } catch (NumberFormatException | NullPointerException ex) {
            throw new InscripcionException("El taller es obligatorio.");
        }
    }
}
