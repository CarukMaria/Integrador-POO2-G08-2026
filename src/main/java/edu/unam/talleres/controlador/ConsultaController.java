package edu.unam.talleres.controlador;

import java.util.List;

import edu.unam.talleres.dto.ConsultaFormulario;
import edu.unam.talleres.servicio.ConsultaService;
import edu.unam.talleres.servicio.ConsultaService.ConsultaResultado;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/talleres")
public class ConsultaController {

    private final ConsultaService consultas;

    public ConsultaController(ConsultaService consultas) {
        this.consultas = consultas;
    }

    @GetMapping("")
    public String consultar(@RequestParam(required = false) Long tallerId, Model model) {
        if (tallerId == null) {
            model.addAttribute("formulario",
                    new ConsultaFormulario(consultas.talleres(), "", null, List.of(), false));
            return "consultar/inscriptos";
        }
        ConsultaResultado resultado = consultas.consulta(tallerId);
        if (resultado == null) {
            return "redirect:/talleres";
        }
        model.addAttribute("formulario", new ConsultaFormulario(consultas.talleres(), tallerId.toString(),
                resultado.tallerNombre(), resultado.inscriptos(), true));
        return "consultar/inscriptos";
    }
}
