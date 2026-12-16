package edu.unam.talleres;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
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
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class UC001DarDeAltaUnTallerTest {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    private static final String MENSAJE_ALTA = "Taller dado de alta.";

    private static final String ERROR_ORDEN_FECHAS = "Las fechas no cumplen el orden requerido.";

    private static final Instant INSTANTE = Instant.parse("2026-12-16T15:00:00Z");

    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");

    private static final LocalDate HOY = LocalDate.of(2026, 12, 16);

    private static final LocalDate INICIO = HOY.plusDays(7);

    private static final LocalDate LIMITE = HOY.plusDays(5);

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
                .param("fechaInicio", fecha(INICIO))
                .param("fechaLimiteInscripcion", fecha(LIMITE))
                .param("cupo", "10"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/talleres/nuevo"))
                .andExpect(flash().attribute("mensaje", MENSAJE_ALTA));

        assertEquals(1, talleres.count());
        Taller taller = talleres.findAll().get(0);
        assertEquals("Taller de huerta", taller.getNombre());
        assertEquals(INICIO, jdbc.queryForObject(
                "select fecha_inicio from taller where id = ?", LocalDate.class, taller.getId()));
        assertEquals(LIMITE, jdbc.queryForObject(
                "select fecha_limite_inscripcion from taller where id = ?", LocalDate.class, taller.getId()));
        assertEquals(HOY, jdbc.queryForObject(
                "select fecha_alta from taller where id = ?", LocalDate.class, taller.getId()));
        assertEquals(10, jdbc.queryForObject(
                "select cupo from taller where id = ?", Integer.class, taller.getId()));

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
                .param("fechaInicio", fecha(INICIO))
                .param("fechaLimiteInscripcion", fecha(LIMITE))
                .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("   ", fecha(INICIO), fecha(LIMITE), "10",
                                "El nombre es obligatorio.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-001")
    void rechazaNombreFaltanteSinPerderLosDatos() throws Exception {
        mockMvc.perform(post("/talleres")
                .param("nombre", "")
                .param("fechaInicio", fecha(INICIO))
                .param("fechaLimiteInscripcion", fecha(LIMITE))
                .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("", fecha(INICIO), fecha(LIMITE), "10",
                                "El nombre es obligatorio.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-001")
    void rechazaFechaDeInicioConFormatoInvalidoSinPerderLosDatos() throws Exception {
        mockMvc.perform(post("/talleres")
                .param("nombre", "Taller de huerta")
                .param("fechaInicio", "32/13/2026")
                .param("fechaLimiteInscripcion", fecha(LIMITE))
                .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Taller de huerta", "32/13/2026", fecha(LIMITE), "10",
                                "La fecha se carga con formato dd/mm/aaaa.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-001")
    void rechazaFechaDeInicioFaltanteSinPerderLosDatos() throws Exception {
        mockMvc.perform(post("/talleres")
                .param("nombre", "Taller de huerta")
                .param("fechaInicio", "")
                .param("fechaLimiteInscripcion", fecha(LIMITE))
                .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Taller de huerta", "", fecha(LIMITE), "10",
                                "La fecha se carga con formato dd/mm/aaaa.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-001")
    void rechazaFechaLimiteDeInscripcionConFormatoInvalidoSinPerderLosDatos() throws Exception {
        mockMvc.perform(post("/talleres")
                .param("nombre", "Taller de huerta")
                .param("fechaInicio", fecha(INICIO))
                .param("fechaLimiteInscripcion", "32/13/2026")
                .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Taller de huerta", fecha(INICIO), "32/13/2026", "10",
                                "La fecha se carga con formato dd/mm/aaaa.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A2: Fechas fuera de orden", businessRules = "BR-003")
    void rechazaFechaLimiteIgualAFechaDeAltaSinPerderLosDatos() throws Exception {
        mockMvc.perform(post("/talleres")
                .param("nombre", "Taller de huerta")
                .param("fechaInicio", fecha(INICIO))
                .param("fechaLimiteInscripcion", fecha(HOY))
                .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Taller de huerta", fecha(INICIO), fecha(HOY), "10",
                                ERROR_ORDEN_FECHAS)));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A2: Fechas fuera de orden", businessRules = "BR-003")
    void rechazaFechaLimitePosteriorAFechaDeInicioSinPerderLosDatos() throws Exception {
        mockMvc.perform(post("/talleres")
                .param("nombre", "Taller de huerta")
                .param("fechaInicio", fecha(INICIO))
                .param("fechaLimiteInscripcion", fecha(INICIO.plusDays(1)))
                .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Taller de huerta", fecha(INICIO),
                                fecha(INICIO.plusDays(1)), "10", ERROR_ORDEN_FECHAS)));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-004")
    void rechazaCupoFaltanteSinPerderLosDatos() throws Exception {
        mockMvc.perform(post("/talleres")
                .param("nombre", "Taller de huerta")
                .param("fechaInicio", fecha(INICIO))
                .param("fechaLimiteInscripcion", fecha(LIMITE))
                .param("cupo", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Taller de huerta", fecha(INICIO), fecha(LIMITE), "",
                                "El cupo debe ser un número entero mayor que cero y menor o igual a cien.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-004")
    void rechazaCupoNoNumericoSinPerderLosDatos() throws Exception {
        mockMvc.perform(post("/talleres")
                .param("nombre", "Taller de huerta")
                .param("fechaInicio", fecha(INICIO))
                .param("fechaLimiteInscripcion", fecha(LIMITE))
                .param("cupo", "diez"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Taller de huerta", fecha(INICIO), fecha(LIMITE), "diez",
                                "El cupo debe ser un número entero mayor que cero y menor o igual a cien.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-004")
    void rechazaCupoCeroSinPerderLosDatos() throws Exception {
        mockMvc.perform(post("/talleres")
                .param("nombre", "Taller de huerta")
                .param("fechaInicio", fecha(INICIO))
                .param("fechaLimiteInscripcion", fecha(LIMITE))
                .param("cupo", "0"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Taller de huerta", fecha(INICIO), fecha(LIMITE), "0",
                                "El cupo debe ser un número entero mayor que cero y menor o igual a cien.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-004")
    void rechazaCupoNegativoSinPerderLosDatos() throws Exception {
        mockMvc.perform(post("/talleres")
                .param("nombre", "Taller de huerta")
                .param("fechaInicio", fecha(INICIO))
                .param("fechaLimiteInscripcion", fecha(LIMITE))
                .param("cupo", "-5"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Taller de huerta", fecha(INICIO), fecha(LIMITE), "-5",
                                "El cupo debe ser un número entero mayor que cero y menor o igual a cien.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-004")
    void rechazaCupoMayorACienSinPerderLosDatos() throws Exception {
        mockMvc.perform(post("/talleres")
                .param("nombre", "Taller de huerta")
                .param("fechaInicio", fecha(INICIO))
                .param("fechaLimiteInscripcion", fecha(LIMITE))
                .param("cupo", "101"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        FormularioAltaTaller.conError("Taller de huerta", fecha(INICIO), fecha(LIMITE), "101",
                                "El cupo debe ser un número entero mayor que cero y menor o igual a cien.")));

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A3: El bedel abandona el alta")
    void abandonarElAltaNoCreaNingunTaller() throws Exception {
        mockMvc.perform(get("/talleres/nuevo"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("inicio/principal"));

        assertEquals(0, talleres.count());

        mockMvc.perform(get("/talleres/nuevo"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("formulario", FormularioAltaTaller.vacio()));
    }

    @TestConfiguration
    static class RelojFijo {

        @Bean
        @Primary
        Clock relojFijo() {
            return Clock.fixed(INSTANTE, ZONA);
        }
    }
}
