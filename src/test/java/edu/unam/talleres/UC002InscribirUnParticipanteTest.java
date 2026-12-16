package edu.unam.talleres;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import edu.unam.talleres.dto.FormularioInscripcion;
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
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class UC002InscribirUnParticipanteTest {

    private static final String MENSAJE_INSCRIPCION = "Participante inscripto.";

    private static final String NOMBRE_TALLER = "Taller de huerta";

    private static final String SIN_TALLERES = "No hay talleres con inscripción abierta.";

    private static final String INSCRIPCION_CERRADA = "La inscripción del taller ya cerró.";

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

    @MockitoSpyBean
    private InscripcionService servicioInscripciones;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void limpiarBase() {
        inscripciones.deleteAll();
        talleres.deleteAll();
    }

    private Taller tallerAbierto(int cupo) {
        return talleres.save(new Taller(NOMBRE_TALLER, INICIO, LIMITE, HOY, cupo));
    }

    private Taller tallerCerrado(int cupo) {
        return talleres.save(new Taller(NOMBRE_TALLER, INICIO, HOY.minusDays(1), HOY.minusDays(2), cupo));
    }

    private TallerOpcion opcion(Taller taller) {
        return new TallerOpcion(taller.getId(), NOMBRE_TALLER);
    }

    private void inscribirVigente(Taller taller, String nombre, String documento) {
        servicioInscripciones.inscribir(taller.getId(), nombre, documento);
    }

    private void inscribirCancelada(Taller taller, String nombre, String documento) {
        jdbc.update("insert into inscripcion (taller_id, nombre, documento, estado) values (?, ?, ?, 'CANCELADA')",
                taller.getId(), nombre, documento);
    }

    private long vigentes(Taller taller) {
        return jdbc.queryForObject("select count(*) from inscripcion where taller_id = ? and estado = 'VIGENTE'",
                Long.class, taller.getId());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: No hay talleres con inscripción abierta")
    void avisaCuandoNoHayTalleresConInscripcionAbierta() throws Exception {
        tallerCerrado(10);

        mockMvc.perform(get("/inscripciones/nueva"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(model().attribute("formulario", new FormularioInscripcion(
                        List.of(), "", "", "", null, null)))
                .andExpect(content().string(containsString(SIN_TALLERES)));
    }

    @Test
    @UseCase(id = "UC-002")
    void muestraElFormularioConLosTalleresDisponibles() throws Exception {
        Taller taller = tallerAbierto(10);

        mockMvc.perform(get("/inscripciones/nueva"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(model().attribute("formulario", new FormularioInscripcion(
                        List.of(opcion(taller)), "", "", "", null, null)));
    }

    @Test
    @UseCase(id = "UC-002", businessRules = "BR-005")
    void inscribeAlParticipanteEnEstadoVigente() throws Exception {
        Taller taller = tallerAbierto(10);

        mockMvc.perform(post("/inscripciones")
                .param("tallerId", taller.getId().toString())
                .param("nombre", "  Ana Perez  ")
                .param("documento", "  12345678  "))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inscripciones/nueva"))
                .andExpect(flash().attribute("mensaje", MENSAJE_INSCRIPCION));

        assertEquals(1, inscripciones.count());
        assertEquals("Ana Perez", jdbc.queryForObject(
                "select nombre from inscripcion where taller_id = ?", String.class, taller.getId()));
        assertEquals("12345678", jdbc.queryForObject(
                "select documento from inscripcion where taller_id = ?", String.class, taller.getId()));
        assertEquals("VIGENTE", jdbc.queryForObject(
                "select estado from inscripcion where taller_id = ?", String.class, taller.getId()));
        assertEquals(1, vigentes(taller));
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Datos faltantes o inválidos", businessRules = "BR-001")
    void rechazaNombreEnBlancoSinPerderLosDatos() throws Exception {
        Taller taller = tallerAbierto(10);

        mockMvc.perform(post("/inscripciones")
                .param("tallerId", taller.getId().toString())
                .param("nombre", "   ")
                .param("documento", "12345678"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(model().attribute("formulario", new FormularioInscripcion(
                        List.of(opcion(taller)), taller.getId().toString(), "   ", "12345678",
                        "El nombre es obligatorio.", null)));

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Datos faltantes o inválidos", businessRules = "BR-001")
    void rechazaDocumentoEnBlancoSinPerderLosDatos() throws Exception {
        Taller taller = tallerAbierto(10);

        mockMvc.perform(post("/inscripciones")
                .param("tallerId", taller.getId().toString())
                .param("nombre", "Ana Perez")
                .param("documento", "   "))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(model().attribute("formulario", new FormularioInscripcion(
                        List.of(opcion(taller)), taller.getId().toString(), "Ana Perez", "   ",
                        "El documento es obligatorio.", null)));

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Datos faltantes o inválidos", businessRules = "BR-001")
    void rechazaTallerFaltanteSinPerderLosDatos() throws Exception {
        Taller taller = tallerAbierto(10);

        mockMvc.perform(post("/inscripciones")
                .param("nombre", "Ana Perez")
                .param("documento", "12345678"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(model().attribute("formulario", new FormularioInscripcion(
                        List.of(opcion(taller)), "", "Ana Perez", "12345678",
                        "El taller es obligatorio.", null)));

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Datos faltantes o inválidos", businessRules = "BR-001")
    void rechazaTallerInexistenteSinPerderLosDatos() throws Exception {
        Taller taller = tallerAbierto(10);

        mockMvc.perform(post("/inscripciones")
                .param("tallerId", "999")
                .param("nombre", "Ana Perez")
                .param("documento", "12345678"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(model().attribute("formulario", new FormularioInscripcion(
                        List.of(opcion(taller)), "999", "Ana Perez", "12345678",
                        "El taller elegido no es válido.", null)));

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Datos faltantes o inválidos", businessRules = "BR-001")
    void rechazaNombreDeMasDeCienCaracteresSinPerderLosDatos() throws Exception {
        Taller taller = tallerAbierto(10);
        String nombre = "a".repeat(101);

        mockMvc.perform(post("/inscripciones")
                .param("tallerId", taller.getId().toString())
                .param("nombre", nombre)
                .param("documento", "12345678"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(model().attribute("formulario", new FormularioInscripcion(
                        List.of(opcion(taller)), taller.getId().toString(), nombre, "12345678",
                        "El nombre admite hasta cien caracteres.", null)));

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Datos faltantes o inválidos", businessRules = "BR-001")
    void rechazaDocumentoDeMasDeNueveCaracteresSinPerderLosDatos() throws Exception {
        Taller taller = tallerAbierto(10);
        String documento = "1234567890";

        mockMvc.perform(post("/inscripciones")
                .param("tallerId", taller.getId().toString())
                .param("nombre", "Ana Perez")
                .param("documento", documento))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(model().attribute("formulario", new FormularioInscripcion(
                        List.of(opcion(taller)), taller.getId().toString(), "Ana Perez", documento,
                        "El documento admite hasta nueve caracteres.", null)));

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", businessRules = "BR-001")
    void aceptaElNombreDeCienCaracteresYElDocumentoDeNueve() throws Exception {
        Taller taller = tallerAbierto(10);
        String nombre = "a".repeat(100);

        mockMvc.perform(post("/inscripciones")
                .param("tallerId", taller.getId().toString())
                .param("nombre", nombre)
                .param("documento", "123456789"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inscripciones/nueva"))
                .andExpect(flash().attribute("mensaje", MENSAJE_INSCRIPCION));

        assertEquals(1, vigentes(taller));
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A4: La inscripción del taller ya cerró", businessRules = "BR-002")
    void rechazaLaInscripcionCuandoElBedelCerroLasInscripciones() throws Exception {
        Taller taller = tallerAbierto(10);
        taller.cerrarInscripciones(HOY);
        talleres.save(taller);

        mockMvc.perform(post("/inscripciones")
                .param("tallerId", taller.getId().toString())
                .param("nombre", "Ana Perez")
                .param("documento", "12345678"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(model().attribute("formulario", new FormularioInscripcion(
                        List.of(), taller.getId().toString(), "Ana Perez", "12345678",
                        INSCRIPCION_CERRADA, null)));

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", businessRules = "BR-002")
    void permiteInscribirHastaLaFechaLimiteInclusive() throws Exception {
        Taller taller = talleres.save(new Taller(NOMBRE_TALLER, HOY.plusDays(1), HOY, HOY.minusDays(1), 10));

        mockMvc.perform(get("/inscripciones/nueva"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("formulario", new FormularioInscripcion(
                        List.of(opcion(taller)), "", "", "", null, null)));

        mockMvc.perform(post("/inscripciones")
                .param("tallerId", taller.getId().toString())
                .param("nombre", "Ana Perez")
                .param("documento", "12345678"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inscripciones/nueva"));

        assertEquals(1, vigentes(taller));
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A4: La inscripción del taller ya cerró", businessRules = "BR-002")
    void rechazaLaInscripcionCuandoCerroElPlazo() throws Exception {
        Taller taller = tallerCerrado(10);

        mockMvc.perform(post("/inscripciones")
                .param("tallerId", taller.getId().toString())
                .param("nombre", "Ana Perez")
                .param("documento", "12345678"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(model().attribute("formulario", new FormularioInscripcion(
                        List.of(), taller.getId().toString(), "Ana Perez", "12345678",
                        INSCRIPCION_CERRADA, null)));

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A5: Cupo completo", businessRules = "BR-003")
    void rechazaLaInscripcionCuandoElCupoEstaCompleto() throws Exception {
        Taller taller = tallerAbierto(1);
        inscribirVigente(taller, "Ana Perez", "11111111");

        mockMvc.perform(post("/inscripciones")
                .param("tallerId", taller.getId().toString())
                .param("nombre", "Beto Gomez")
                .param("documento", "22222222"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(model().attribute("formulario", new FormularioInscripcion(
                        List.of(opcion(taller)), taller.getId().toString(), "Beto Gomez", "22222222",
                        "El taller ya no tiene lugar.", null)));

        assertEquals(1, inscripciones.count());
        assertEquals("Ana Perez", jdbc.queryForObject(
                "select nombre from inscripcion where taller_id = ?", String.class, taller.getId()));
        assertEquals(1, vigentes(taller));
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A5: Cupo completo", businessRules = "BR-003")
    void laInscripcionCanceladaLiberaUnLugarDelCupo() throws Exception {
        Taller taller = tallerAbierto(1);
        inscribirCancelada(taller, "Ana Perez", "11111111");

        mockMvc.perform(post("/inscripciones")
                .param("tallerId", taller.getId().toString())
                .param("nombre", "Beto Gomez")
                .param("documento", "22222222"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inscripciones/nueva"));

        assertEquals(1, vigentes(taller));
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A6: Documento ya inscripto", businessRules = "BR-004")
    void rechazaElDocumentoYaInscripto() throws Exception {
        Taller taller = tallerAbierto(10);
        inscribirVigente(taller, "Ana Perez", "12345678");

        mockMvc.perform(post("/inscripciones")
                .param("tallerId", taller.getId().toString())
                .param("nombre", "Ana Perez")
                .param("documento", " 12345678 "))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(model().attribute("formulario", new FormularioInscripcion(
                        List.of(opcion(taller)), taller.getId().toString(), "Ana Perez", " 12345678 ",
                        "La persona ya está inscripta en el taller.", null)));

        assertEquals(1, inscripciones.count());
        assertEquals(1, vigentes(taller));
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A6: Documento ya inscripto", businessRules = "BR-004")
    void permiteReinscribirUnDocumentoCuyaInscripcionFueCancelada() throws Exception {
        Taller taller = tallerAbierto(10);
        inscribirCancelada(taller, "Ana Perez", "12345678");

        mockMvc.perform(post("/inscripciones")
                .param("tallerId", taller.getId().toString())
                .param("nombre", "Ana Perez")
                .param("documento", "12345678"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inscripciones/nueva"));

        assertEquals(2, inscripciones.count());
        assertEquals(1, vigentes(taller));
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A7: El taller cambió durante la confirmación")
    void avisaCuandoElTallerCambioDuranteLaConfirmacion() throws Exception {
        Taller taller = tallerAbierto(10);
        doThrow(new edu.unam.talleres.modelo.InscripcionException("El taller cambió y la inscripción no quedó hecha."))
                .when(servicioInscripciones).inscribir(eq(taller.getId()), anyString(), anyString());

        mockMvc.perform(post("/inscripciones")
                .param("tallerId", taller.getId().toString())
                .param("nombre", "Ana Perez")
                .param("documento", "12345678"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(model().attribute("formulario", new FormularioInscripcion(
                        List.of(opcion(taller)), taller.getId().toString(), "Ana Perez", "12345678",
                        "El taller cambió y la inscripción no quedó hecha.", null)));

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A3: El bedel abandona la inscripción")
    void abandonarLaInscripcionNoCreaNingunRegistro() throws Exception {
        Taller taller = tallerAbierto(10);

        mockMvc.perform(get("/inscripciones/nueva"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("inicio/principal"));

        assertEquals(0, inscripciones.count());

        mockMvc.perform(get("/inscripciones/nueva"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(model().attribute("formulario", new FormularioInscripcion(
                        List.of(opcion(taller)), "", "", "", null, null)));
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
