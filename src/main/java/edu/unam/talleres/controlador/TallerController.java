package edu.unam.talleres.controlador;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

import edu.unam.talleres.dto.FormularioAltaTaller;
import edu.unam.talleres.modelo.TallerException;
import edu.unam.talleres.servicio.TallerService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/talleres")
public class TallerController {

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private final TallerService talleres;

    public TallerController(TallerService talleres) {
        this.talleres = talleres;
    }

    @GetMapping("/nuevo")
    public String formulario(Model model) {
        Object mensaje = model.getAttribute("mensaje");
        FormularioAltaTaller formulario = FormularioAltaTaller.vacio();
        if (mensaje != null) {
            formulario = new FormularioAltaTaller("", "", "", "", null, mensaje.toString());
        }
        model.addAttribute("formulario", formulario);
        return "alta/formulario";
    }

    @PostMapping
    public String confirmar(@RequestParam(required = false) String nombre,
            @RequestParam(required = false) String fechaInicio,
            @RequestParam(required = false) String fechaLimiteInscripcion,
            @RequestParam(required = false) String cupo, Model model, RedirectAttributes redirect) {
        String nombreEnviado = texto(nombre);
        String inicioEnviado = texto(fechaInicio);
        String limiteEnviado = texto(fechaLimiteInscripcion);
        String cupoEnviado = texto(cupo);
        try {
            talleres.darDeAlta(nombreEnviado, fecha(inicioEnviado), fecha(limiteEnviado), cupo(cupoEnviado));
            redirect.addFlashAttribute("mensaje", "Taller dado de alta.");
            return "redirect:/talleres/nuevo";
        } catch (TallerException ex) {
            model.addAttribute("formulario", FormularioAltaTaller.conError(nombreEnviado, inicioEnviado,
                    limiteEnviado, cupoEnviado, ex.getMessage()));
            return "alta/formulario";
        }
    }

    private String texto(String valor) {
        return valor == null ? "" : valor;
    }

    private LocalDate fecha(String texto) {
        try {
            return LocalDate.parse(texto.strip(), FORMATO_FECHA);
        } catch (DateTimeParseException ex) {
            throw new TallerException("La fecha se carga con formato dd/mm/aaaa.");
        }
    }

    private int cupo(String texto) {
        try {
            return Integer.parseInt(texto.strip());
        } catch (NumberFormatException ex) {
            throw new TallerException("El cupo debe ser un número entero mayor que cero y menor o igual a cien.");
        }
    }
}
