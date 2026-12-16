package edu.unam.talleres;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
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

import edu.unam.talleres.dto.FormularioCierre;
import edu.unam.talleres.dto.TallerOpcion;
import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.Inscripcion;
import edu.unam.talleres.modelo.InscripcionException;
import edu.unam.talleres.modelo.Taller;
import edu.unam.talleres.modelo.TallerException;
import edu.unam.talleres.repositorio.InscripcionRepository;
import edu.unam.talleres.repositorio.TallerRepository;
import edu.unam.talleres.servicio.CierreService;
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
class UC005CerrarLasInscripcionesTest {

    private static final String NOMBRE_TALLER = "Taller de huerta";

    private static final String MENSAJE_CIERRE = "Inscripciones cerradas.";

    private static final String SIN_TALLERES = "No hay talleres con inscripción abierta.";

    private static final String YA_CERRADA = "La inscripción del taller ya está cerrada.";

    private static final String TALLER_CAMBIO = "El taller cambió y el cierre no quedó hecho.";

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

    @MockitoSpyBean
    private CierreService servicioCierres;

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

    private Taller tallerConLimite(LocalDate limite, LocalDate alta) {
        return talleres.save(new Taller(NOMBRE_TALLER, INICIO, limite, alta, 10));
    }

    private Taller tallerCerradoManualmente() {
        Taller taller = tallerAbierto(10);
        taller.cerrarInscripciones(HOY);
        return talleres.save(taller);
    }

    private void inscribirVigente(Taller taller, String nombre, String documento) {
        inscripciones.save(new Inscripcion(taller, nombre, documento));
    }

    private void inscribirCancelada(Taller taller, String nombre, String documento) {
        jdbc.update("insert into inscripcion (taller_id, nombre, documento, estado) values (?, ?, ?, 'CANCELADA')",
                taller.getId(), nombre, documento);
    }

    private boolean cerrado(Taller taller) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "select inscripciones_cerradas from taller where id = ?", Boolean.class, taller.getId()));
    }

    private int cupo(Taller taller) {
        return jdbc.queryForObject("select cupo from taller where id = ?", Integer.class, taller.getId());
    }

    private String estado(Taller taller, String documento) {
        return jdbc.queryForObject("select estado from inscripcion where taller_id = ? and documento = ?",
                String.class, taller.getId(), documento);
    }

    private long vigentes(Taller taller) {
        return jdbc.queryForObject("select count(*) from inscripcion where taller_id = ? and estado = 'VIGENTE'",
                Long.class, taller.getId());
    }

    private static TallerOpcion opcion(Taller taller) {
        return new TallerOpcion(taller.getId(), taller.getNombre());
    }

    @Test
    @UseCase(id = "UC-005")
    void muestraElFormularioConLosTalleresConInscripcionAbierta() throws Exception {
        Taller huerta = tallerAbierto(10);
        // BR-001: el día de la fecha límite, inclusive, la inscripción sigue abierta.
        Taller ceramica = tallerConLimite(HOY, HOY.minusDays(1));
        // BR-001: pasado el límite, el taller ya está cerrado y no se ofrece.
        tallerConLimite(HOY.minusDays(1), HOY.minusDays(2));
        // BR-001: un taller cerrado manualmente tampoco se ofrece.
        tallerCerradoManualmente();

        mockMvc.perform(get("/talleres/cerrar"))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                // Pasos 1 y 2: solo se listan los talleres con inscripción abierta.
                .andExpect(model().attribute("formulario", new FormularioCierre(
                        List.of(opcion(huerta), opcion(ceramica)), "", null, null)));
    }

    @Test
    @UseCase(id = "UC-005", businessRules = { "BR-001", "BR-002" })
    void cierraLasInscripcionesDelTallerElegido() throws Exception {
        Taller taller = tallerAbierto(10);

        mockMvc.perform(post("/talleres/cerrar")
                .param("tallerId", taller.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/talleres/cerrar"))
                .andExpect(flash().attribute("mensaje", MENSAJE_CIERRE));

        // BR-001 y BR-002: el taller queda con inscripción cerrada.
        assertTrue(cerrado(taller));

        // BR-002: ya no se ofrece para cerrar ni para inscribir participantes.
        mockMvc.perform(get("/talleres/cerrar"))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andExpect(model().attribute("formulario", new FormularioCierre(List.of(), "", null, null)))
                .andExpect(content().string(containsString(SIN_TALLERES)));

        assertThrows(InscripcionException.class,
                () -> servicioInscripciones.inscribir(taller.getId(), "Ana Perez", "12345678"));
    }

    @Test
    @UseCase(id = "UC-005", businessRules = "BR-003")
    void elCierreConservaLasInscripcionesYElCupo() throws Exception {
        Taller taller = tallerAbierto(10);
        inscribirVigente(taller, "Ana Perez", "12345678");
        inscribirCancelada(taller, "Beto Gomez", "22222222");

        mockMvc.perform(post("/talleres/cerrar")
                .param("tallerId", taller.getId().toString()))
                .andExpect(status().is3xxRedirection());

        // BR-003: las inscripciones existentes se conservan sin cambios.
        assertEquals(2, inscripciones.count());
        assertEquals(1, vigentes(taller));
        assertEquals(EstadoInscripcion.VIGENTE.name(), estado(taller, "12345678"));
        assertEquals(EstadoInscripcion.CANCELADA.name(), estado(taller, "22222222"));
        // BR-003: el cupo del taller no se modifica.
        assertEquals(10, cupo(taller));
        assertTrue(cerrado(taller));
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A1: No hay talleres con inscripción abierta")
    void avisaCuandoNoHayTalleresConInscripcionAbierta() throws Exception {
        tallerConLimite(HOY.minusDays(1), HOY.minusDays(2));
        tallerCerradoManualmente();

        mockMvc.perform(get("/talleres/cerrar"))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andExpect(model().attribute("formulario", new FormularioCierre(List.of(), "", null, null)))
                // El sistema avisa en español que no hay talleres con inscripción abierta.
                .andExpect(content().string(containsString(SIN_TALLERES)))
                .andExpect(content().string(not(containsString("name=\"tallerId\""))));
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A2: El bedel abandona el cierre")
    void abandonarElCierreNoCambiaNingunTaller() throws Exception {
        Taller taller = tallerAbierto(10);
        inscribirVigente(taller, "Ana Perez", "12345678");

        mockMvc.perform(get("/talleres/cerrar"))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("inicio/principal"));

        // Abandonar descarta el cierre: el taller sigue abierto y sus inscripciones intactas.
        assertFalse(cerrado(taller));
        assertEquals(1, vigentes(taller));

        // Al volver, el taller se sigue ofreciendo para cerrar.
        mockMvc.perform(get("/talleres/cerrar"))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andExpect(model().attribute("formulario", new FormularioCierre(
                        List.of(opcion(taller)), "", null, null)));
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A3: El taller ya no tiene inscripción abierta", businessRules = "BR-001")
    void avisaCuandoElTallerYaTieneLaInscripcionCerrada() throws Exception {
        Taller abierto = tallerAbierto(10);
        Taller cerrado = tallerCerradoManualmente();

        mockMvc.perform(post("/talleres/cerrar")
                .param("tallerId", cerrado.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andExpect(model().attribute("formulario", new FormularioCierre(
                        List.of(opcion(abierto)), cerrado.getId().toString(), YA_CERRADA, null)))
                .andExpect(content().string(containsString(YA_CERRADA)));

        // Ningún taller cambia de estado.
        assertTrue(cerrado(cerrado));
        assertFalse(cerrado(abierto));
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A3: El taller ya no tiene inscripción abierta", businessRules = "BR-001")
    void avisaCuandoPasoLaFechaLimiteDeInscripcion() throws Exception {
        Taller abierto = tallerAbierto(10);
        Taller vencido = tallerConLimite(HOY.minusDays(1), HOY.minusDays(2));

        mockMvc.perform(post("/talleres/cerrar")
                .param("tallerId", vencido.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andExpect(model().attribute("formulario", new FormularioCierre(
                        List.of(opcion(abierto)), vencido.getId().toString(), YA_CERRADA, null)));

        // BR-001: el taller vencido no queda cerrado manualmente ni el abierto cambia.
        assertFalse(cerrado(vencido));
        assertFalse(cerrado(abierto));
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A3: El taller ya no tiene inscripción abierta", businessRules = "BR-001")
    void avisaCuandoNoSeEligeTaller() throws Exception {
        Taller abierto = tallerAbierto(10);

        mockMvc.perform(post("/talleres/cerrar"))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andExpect(model().attribute("formulario", new FormularioCierre(
                        List.of(opcion(abierto)), "", "El taller es obligatorio.", null)));

        assertFalse(cerrado(abierto));
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A3: El taller ya no tiene inscripción abierta", businessRules = "BR-001")
    void avisaCuandoElTallerNoExiste() throws Exception {
        Taller abierto = tallerAbierto(10);

        mockMvc.perform(post("/talleres/cerrar")
                .param("tallerId", "999"))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andExpect(model().attribute("formulario", new FormularioCierre(
                        List.of(opcion(abierto)), "999", "El taller elegido no es válido.", null)));

        assertFalse(cerrado(abierto));
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A4: El taller cambió durante la confirmación")
    void avisaCuandoElTallerCambioDuranteLaConfirmacion() throws Exception {
        Taller taller = tallerAbierto(10);
        doThrow(new TallerException(TALLER_CAMBIO)).when(servicioCierres).cerrar(taller.getId());

        mockMvc.perform(post("/talleres/cerrar")
                .param("tallerId", taller.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andExpect(model().attribute("formulario", new FormularioCierre(
                        List.of(opcion(taller)), taller.getId().toString(), TALLER_CAMBIO, null)))
                .andExpect(content().string(containsString(TALLER_CAMBIO)));

        // El cierre no quedó hecho: el taller sigue abierto.
        assertFalse(cerrado(taller));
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
