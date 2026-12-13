package edu.unam.talleres;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;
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
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class UC002InscribirUnParticipanteTest {

    private static final String MENSAJE_INSCRIPCION = "Participante inscripto.";

    private static final String NOMBRE_TALLER = "Taller de huerta";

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
        return talleres.save(new Taller(NOMBRE_TALLER, LocalDate.now().plusDays(1), cupo));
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
    @UseCase(id = "UC-002", businessRules = "BR-004")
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
        // Los datos se guardan sin espacios y la inscripción nace vigente (BR-004).
        assertEquals("Ana Perez", jdbc.queryForObject(
                "select nombre from inscripcion where taller_id = ?", String.class, taller.getId()));
        assertEquals("12345678", jdbc.queryForObject(
                "select documento from inscripcion where taller_id = ?", String.class, taller.getId()));
        assertEquals("VIGENTE", jdbc.queryForObject(
                "select estado from inscripcion where taller_id = ?", String.class, taller.getId()));
        // El taller tiene un lugar disponible menos.
        assertEquals(1, vigentes(taller));
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-001")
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
    @UseCase(id = "UC-002", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-001")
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
    @UseCase(id = "UC-002", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-001")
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
    @UseCase(id = "UC-002", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-001")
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
    @UseCase(id = "UC-002", scenario = "A2: Cupo completo", businessRules = "BR-002")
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

        // No se crea una inscripción y la vigente existente no se modifica.
        assertEquals(1, inscripciones.count());
        assertEquals("Ana Perez", jdbc.queryForObject(
                "select nombre from inscripcion where taller_id = ?", String.class, taller.getId()));
        assertEquals(1, vigentes(taller));
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Cupo completo", businessRules = "BR-002")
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
    @UseCase(id = "UC-002", scenario = "A3: Documento ya inscripto", businessRules = "BR-003")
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
    @UseCase(id = "UC-002", scenario = "A3: Documento ya inscripto", businessRules = "BR-003")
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
    @UseCase(id = "UC-002", scenario = "A4: El taller cambió durante la confirmación")
    void avisaCuandoElTallerCambioDuranteLaConfirmacion() throws Exception {
        Taller taller = tallerAbierto(10);
        // Simula la carrera que ADR-003 detecta con bloqueo optimista.
        doThrow(new ObjectOptimisticLockingFailureException(Taller.class, taller.getId()))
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
    @UseCase(id = "UC-002", scenario = "A5: El bedel abandona la inscripción")
    void abandonarLaInscripcionNoCreaNingunRegistro() throws Exception {
        Taller taller = tallerAbierto(10);

        mockMvc.perform(get("/inscripciones/nueva"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("inicio/principal"));

        assertEquals(0, inscripciones.count());

        // Al volver, el formulario está vacío: los datos ingresados se descartaron.
        mockMvc.perform(get("/inscripciones/nueva"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(model().attribute("formulario", new FormularioInscripcion(
                        List.of(opcion(taller)), "", "", "", null, null)));
    }
}
