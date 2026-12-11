package edu.unam.talleres.controlador;

import edu.unam.talleres.dto.FormularioCancelacion;
import edu.unam.talleres.modelo.InscripcionException;
import edu.unam.talleres.servicio.CancelacionService;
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
public class CancelacionController {

    private final CancelacionService cancelaciones;

    public CancelacionController(CancelacionService cancelaciones) {
        this.cancelaciones = cancelaciones;
    }

    @GetMapping("/cancelar")
    public String formulario(Model model) {
        Object mensaje = model.getAttribute("mensaje");
        model.addAttribute("formulario", new FormularioCancelacion(cancelaciones.vigentes(), "", null,
                mensaje == null ? null : mensaje.toString()));
        return "cancelar/formulario";
    }

    @PostMapping("/cancelar")
    public String confirmar(@RequestParam(required = false) String inscripcionId,
            Model model, RedirectAttributes redirect) {
        try {
            cancelaciones.cancelar(inscripcion(inscripcionId));
            redirect.addFlashAttribute("mensaje", "Inscripción cancelada.");
            return "redirect:/inscripciones/cancelar";
        } catch (InscripcionException ex) {
            model.addAttribute("formulario", new FormularioCancelacion(cancelaciones.vigentes(),
                    inscripcionId == null ? "" : inscripcionId, ex.getMessage(), null));
            return "cancelar/formulario";
        } catch (ObjectOptimisticLockingFailureException ex) {
            // UC-003 A1: al confirmar, la inscripción ya no está vigente.
            model.addAttribute("formulario", new FormularioCancelacion(cancelaciones.vigentes(),
                    inscripcionId == null ? "" : inscripcionId,
                    "La inscripción ya no está vigente.", null));
            return "cancelar/formulario";
        }
    }

    private Long inscripcion(String texto) {
        try {
            return Long.valueOf(texto.strip());
        } catch (NumberFormatException | NullPointerException ex) {
            throw new InscripcionException("La inscripción ya no está vigente.");
        }
    }
}
