package edu.unam.talleres;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import edu.unam.talleres.dto.FormularioAltaTaller;
import edu.unam.talleres.dto.TallerOpcion;
import edu.unam.talleres.modelo.Taller;
import edu.unam.talleres.repositorio.InscripcionRepository;
import edu.unam.talleres.repositorio.TallerRepository;
import edu.unam.talleres.servicio.InscripcionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class UC001DarDeAltaUnTallerTest {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    private static final String MENSAJE_ALTA = "Taller dado de alta.";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TallerRepository talleres;

    @Autowired
    private InscripcionRepository inscripciones;

    @Autowired
    private InscripcionService servicioInscripciones;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void limpiarBase() {
        inscripciones.deleteAll();
        talleres.deleteAll();
    }

    private static String fecha(LocalDate fecha) {
        return fecha.format(FORMATO);
    }

    private static LocalDate manana() {
        return LocalDate.now().plusDays(1);
    }

    @Test
    @UseCase(id = "UC-001")
    void muestraElFormularioDeAlta() throws Exception {
        mockMvc.perform(get("/talleres/nuevo"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario", FormularioAltaTaller.vacio()));
    }

    @Test
    @UseCase(id = "UC-001", businessRules = "BR-003")
    void daDeAltaElTallerAbierto() throws Exception {
        mockMvc.perform(post("/talleres")
                .param("nombre", "  Taller de huerta  ")
                .param("fecha", fecha(manana()))
                .param("cupo", "10"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/talleres/nuevo"))
                .andExpect(flash().attribute("mensaje", MENSAJE_ALTA));

        assertEquals(1, talleres.count());
        Taller taller = talleres.findAll().get(0);
        assertEquals("Taller de huerta", taller.getNombre());
        // La fecha y el cupo se verifican contra la fila persistida.
        assertEquals(manana(), jdbc.queryForObject(
                "select fecha from taller where id = ?", LocalDate.class, taller.getId()));
        assertEquals(10, jdbc.queryForObject(
                "select cupo from taller where id = ?", Integer.class, taller.getId()));

        // BR-003: el taller queda abierto y puede recibir inscripciones.
        assertEquals(List.of(new TallerOpcion(taller.getId(), "Taller de huerta")),
                servicioInscripciones.talleres());

        servicioInscripciones.inscribir(taller.getId(), "Ana Perez", "12345678");
        assertEquals(1, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-001")
    void rechazaNombreEnBlancoSinPerderLosDatos() throws Exception {
        mockMvc.perform(post("/talleres")
                .param("nombre", "   ")
                .param("fecha", fecha(manana()))
                .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("   ", fecha(manana()), "10",
                                "El nombre es obligatorio.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-001")
    void rechazaNombreFaltanteSinPerderLosDatos() throws Exception {
        mockMvc.perform(post("/talleres")
                .param("nombre", "")
                .param("fecha", fecha(manana()))
                .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("", fecha(manana()), "10",
                                "El nombre es obligatorio.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-001")
    void rechazaFechaConFormatoInvalidoSinPerderLosDatos() throws Exception {
        mockMvc.perform(post("/talleres")
                .param("nombre", "Taller de huerta")
                .param("fecha", "32/13/2026")
                .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Taller de huerta", "32/13/2026", "10",
                                "La fecha se carga con formato dd/mm/aaaa.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-001")
    void rechazaFechaFaltanteSinPerderLosDatos() throws Exception {
        mockMvc.perform(post("/talleres")
                .param("nombre", "Taller de huerta")
                .param("fecha", "")
                .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Taller de huerta", "", "10",
                                "La fecha se carga con formato dd/mm/aaaa.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-001")
    void rechazaFechaDeHoySinPerderLosDatos() throws Exception {
        mockMvc.perform(post("/talleres")
                .param("nombre", "Taller de huerta")
                .param("fecha", fecha(LocalDate.now()))
                .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Taller de huerta", fecha(LocalDate.now()), "10",
                                "La fecha debe ser posterior a la fecha actual.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-001")
    void rechazaFechaPasadaSinPerderLosDatos() throws Exception {
        String ayer = fecha(LocalDate.now().minusDays(1));

        mockMvc.perform(post("/talleres")
                .param("nombre", "Taller de huerta")
                .param("fecha", ayer)
                .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Taller de huerta", ayer, "10",
                                "La fecha debe ser posterior a la fecha actual.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-002")
    void rechazaCupoFaltanteSinPerderLosDatos() throws Exception {
        mockMvc.perform(post("/talleres")
                .param("nombre", "Taller de huerta")
                .param("fecha", fecha(manana()))
                .param("cupo", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Taller de huerta", fecha(manana()), "",
                                "El cupo debe ser un número entero mayor que cero y menor o igual a cien.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-002")
    void rechazaCupoNoNumericoSinPerderLosDatos() throws Exception {
        mockMvc.perform(post("/talleres")
                .param("nombre", "Taller de huerta")
                .param("fecha", fecha(manana()))
                .param("cupo", "diez"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Taller de huerta", fecha(manana()), "diez",
                                "El cupo debe ser un número entero mayor que cero y menor o igual a cien.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-002")
    void rechazaCupoCeroSinPerderLosDatos() throws Exception {
        mockMvc.perform(post("/talleres")
                .param("nombre", "Taller de huerta")
                .param("fecha", fecha(manana()))
                .param("cupo", "0"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Taller de huerta", fecha(manana()), "0",
                                "El cupo debe ser un número entero mayor que cero y menor o igual a cien.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-002")
    void rechazaCupoNegativoSinPerderLosDatos() throws Exception {
        mockMvc.perform(post("/talleres")
                .param("nombre", "Taller de huerta")
                .param("fecha", fecha(manana()))
                .param("cupo", "-5"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Taller de huerta", fecha(manana()), "-5",
                                "El cupo debe ser un número entero mayor que cero y menor o igual a cien.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-002")
    void rechazaCupoMayorACienSinPerderLosDatos() throws Exception {
        mockMvc.perform(post("/talleres")
                .param("nombre", "Taller de huerta")
                .param("fecha", fecha(manana()))
                .param("cupo", "101"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Taller de huerta", fecha(manana()), "101",
                                "El cupo debe ser un número entero mayor que cero y menor o igual a cien.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A2: El bedel abandona el alta")
    void abandonarElAltaNoCreaNingunTaller() throws Exception {
        mockMvc.perform(get("/talleres/nuevo"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("inicio/principal"));

        assertEquals(0, talleres.count());

        // Al volver, el formulario está vacío: los datos ingresados se descartaron.
        mockMvc.perform(get("/talleres/nuevo"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("formulario", FormularioAltaTaller.vacio()));
    }
}
