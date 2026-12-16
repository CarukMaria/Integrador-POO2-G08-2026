package edu.unam.talleres;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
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
import java.util.List;

import edu.unam.talleres.dto.FormularioCancelacion;
import edu.unam.talleres.dto.InscripcionOpcion;
import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.Inscripcion;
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
class UC003CancelarUnaInscripcionTest {

    private static final String NOMBRE_TALLER = "Taller de huerta";

    private static final String MENSAJE_CANCELACION = "Inscripción cancelada.";

    private static final String ERROR_NO_VIGENTE = "La inscripción ya no está vigente.";

    private static final Instant INSTANTE = Instant.parse("2026-12-16T15:00:00Z");

    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");

    private static final LocalDate HOY = LocalDate.of(2026, 12, 16);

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

    private Taller tallerAbierto(int cupo) {
        return talleres.save(new Taller(NOMBRE_TALLER, HOY.plusDays(7), HOY.plusDays(5), HOY, cupo));
    }

    private Long inscribirVigente(Taller taller, String nombre, String documento) {
        return inscripciones.save(new Inscripcion(taller, nombre, documento)).getId();
    }

    private Long inscribirCancelada(Taller taller, String nombre, String documento) {
        jdbc.update("insert into inscripcion (taller_id, nombre, documento, estado) values (?, ?, ?, 'CANCELADA')",
                taller.getId(), nombre, documento);
        return jdbc.queryForObject("select id from inscripcion where taller_id = ? and documento = ?",
                Long.class, taller.getId(), documento);
    }

    private String estado(Long inscripcionId) {
        return jdbc.queryForObject("select estado from inscripcion where id = ?", String.class, inscripcionId);
    }

    private long vigentes(Taller taller) {
        return jdbc.queryForObject("select count(*) from inscripcion where taller_id = ? and estado = 'VIGENTE'",
                Long.class, taller.getId());
    }

    private static InscripcionOpcion opcion(Long id, Taller taller, String nombre, String documento) {
        return new InscripcionOpcion(id, taller.getNombre(), nombre, documento);
    }

    @Test
    @UseCase(id = "UC-003")
    void muestraLasInscripcionesVigentesConSuTallerNombreYDocumento() throws Exception {
        Taller taller = tallerAbierto(10);
        Long vigente = inscribirVigente(taller, "Ana Perez", "12345678");
        inscribirCancelada(taller, "Beto Gomez", "22222222");

        mockMvc.perform(get("/inscripciones/cancelar"))
                .andExpect(status().isOk())
                .andExpect(view().name("cancelar/formulario"))
                // La cancelada no se ofrece: solo se listan las vigentes.
                .andExpect(model().attribute("formulario", new FormularioCancelacion(
                        List.of(opcion(vigente, taller, "Ana Perez", "12345678")), "", null, null)));
    }

    @Test
    @UseCase(id = "UC-003", businessRules = { "BR-001", "BR-002" })
    void cancelaLaInscripcionElegida() throws Exception {
        Taller taller = tallerAbierto(10);
        Long vigente = inscribirVigente(taller, "Ana Perez", "12345678");

        mockMvc.perform(post("/inscripciones/cancelar")
                .param("inscripcionId", vigente.toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inscripciones/cancelar"))
                .andExpect(flash().attribute("mensaje", MENSAJE_CANCELACION));

        // BR-001: la inscripción vigente pasa a cancelada.
        assertEquals(EstadoInscripcion.CANCELADA.name(), estado(vigente));
        // BR-002: la inscripción no se borra, se conserva como constancia.
        assertEquals(1, inscripciones.count());
        assertEquals(0, vigentes(taller));
    }

    @Test
    @UseCase(id = "UC-003", businessRules = "BR-003")
    void elLugarVuelveAlCupoDelTaller() throws Exception {
        Taller taller = tallerAbierto(1);
        Long vigente = inscribirVigente(taller, "Ana Perez", "12345678");

        mockMvc.perform(post("/inscripciones/cancelar")
                .param("inscripcionId", vigente.toString()))
                .andExpect(status().is3xxRedirection());

        // El cupo estaba completo; tras la cancelación vuelve a haber un lugar.
        assertEquals(0, vigentes(taller));
        assertDoesNotThrow(() -> servicioInscripciones.inscribir(taller.getId(), "Beto Gomez", "22222222"));
        assertEquals(1, vigentes(taller));
    }

    @Test
    @UseCase(id = "UC-003", scenario = "A1: La inscripción ya no está vigente", businessRules = "BR-001")
    void avisaCuandoLaInscripcionYaNoEstaVigente() throws Exception {
        Taller taller = tallerAbierto(10);
        Long cancelada = inscribirCancelada(taller, "Ana Perez", "12345678");

        mockMvc.perform(post("/inscripciones/cancelar")
                .param("inscripcionId", cancelada.toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("cancelar/formulario"))
                .andExpect(model().attribute("formulario", new FormularioCancelacion(
                        List.of(), cancelada.toString(), ERROR_NO_VIGENTE, null)));

        // Ninguna inscripción cambia de estado.
        assertEquals(EstadoInscripcion.CANCELADA.name(), estado(cancelada));
        assertEquals(1, inscripciones.count());
        assertEquals(0, vigentes(taller));
    }

    @Test
    @UseCase(id = "UC-003", scenario = "A1: La inscripción ya no está vigente", businessRules = "BR-001")
    void avisaCuandoLaInscripcionNoExiste() throws Exception {
        Taller taller = tallerAbierto(10);
        Long vigente = inscribirVigente(taller, "Ana Perez", "12345678");

        mockMvc.perform(post("/inscripciones/cancelar")
                .param("inscripcionId", "999"))
                .andExpect(status().isOk())
                .andExpect(view().name("cancelar/formulario"))
                .andExpect(model().attribute("formulario", new FormularioCancelacion(
                        List.of(opcion(vigente, taller, "Ana Perez", "12345678")), "999",
                        ERROR_NO_VIGENTE, null)));

        // Las inscripciones vigentes siguen vigentes.
        assertEquals(EstadoInscripcion.VIGENTE.name(), estado(vigente));
        assertEquals(1, vigentes(taller));
    }

    @Test
    @UseCase(id = "UC-003", scenario = "A1: La inscripción ya no está vigente", businessRules = "BR-001")
    void avisaCuandoNoSeEligeInscripcion() throws Exception {
        Taller taller = tallerAbierto(10);
        Long vigente = inscribirVigente(taller, "Ana Perez", "12345678");

        mockMvc.perform(post("/inscripciones/cancelar"))
                .andExpect(status().isOk())
                .andExpect(view().name("cancelar/formulario"))
                .andExpect(model().attribute("formulario", new FormularioCancelacion(
                        List.of(opcion(vigente, taller, "Ana Perez", "12345678")), "",
                        ERROR_NO_VIGENTE, null)));

        assertEquals(EstadoInscripcion.VIGENTE.name(), estado(vigente));
        assertEquals(1, vigentes(taller));
    }

    @Test
    @UseCase(id = "UC-003", scenario = "A2: El bedel abandona la cancelación")
    void abandonarLaCancelacionNoCambiaNingunEstado() throws Exception {
        Taller taller = tallerAbierto(10);
        Long vigente = inscribirVigente(taller, "Ana Perez", "12345678");

        mockMvc.perform(get("/inscripciones/cancelar"))
                .andExpect(status().isOk())
                .andExpect(view().name("cancelar/formulario"));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("inicio/principal"));

        // La inscripción sigue vigente: abandonar no cancela nada.
        assertEquals(EstadoInscripcion.VIGENTE.name(), estado(vigente));
        assertEquals(1, vigentes(taller));

        // Al volver, la inscripción se sigue ofreciendo para cancelar.
        mockMvc.perform(get("/inscripciones/cancelar"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("formulario", new FormularioCancelacion(
                        List.of(opcion(vigente, taller, "Ana Perez", "12345678")), "", null, null)));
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
