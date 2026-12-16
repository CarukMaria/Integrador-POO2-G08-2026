package edu.unam.talleres;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;
import java.util.List;

import edu.unam.talleres.dto.ConsultaFormulario;
import edu.unam.talleres.dto.InscriptoOpcion;
import edu.unam.talleres.dto.TallerOpcion;
import edu.unam.talleres.modelo.Inscripcion;
import edu.unam.talleres.modelo.Taller;
import edu.unam.talleres.repositorio.InscripcionRepository;
import edu.unam.talleres.repositorio.TallerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class UC004ConsultarInscriptosTest {

    private static final String NOMBRE_TALLER = "Taller de huerta";

    private static final String MENSAJE_SIN_INSCRIPTOS = "El taller no tiene inscriptos vigentes.";

    private static final LocalDate HOY = LocalDate.of(2026, 12, 16);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TallerRepository talleres;

    @Autowired
    private InscripcionRepository inscripciones;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void limpiarBase() {
        inscripciones.deleteAll();
        talleres.deleteAll();
    }

    private Taller tallerAbierto(String nombre) {
        return talleres.save(new Taller(nombre, HOY.plusDays(7), HOY.plusDays(5), HOY, 10));
    }

    private void inscribirVigente(Taller taller, String nombre, String documento) {
        inscripciones.save(new Inscripcion(taller, nombre, documento));
    }

    private void inscribirCancelada(Taller taller, String nombre, String documento) {
        jdbc.update("insert into inscripcion (taller_id, nombre, documento, estado) values (?, ?, ?, 'CANCELADA')",
                taller.getId(), nombre, documento);
    }

    @Test
    @UseCase(id = "UC-004")
    void muestraElFormularioConLosTalleres() throws Exception {
        Taller huerta = tallerAbierto(NOMBRE_TALLER);
        Taller ceramica = tallerAbierto("Taller de cerámica");

        mockMvc.perform(get("/talleres"))
                .andExpect(status().isOk())
                .andExpect(view().name("consultar/inscriptos"))
                // Sin taller elegido no se consulta ningún inscripto (pasos 1 y 2).
                .andExpect(model().attribute("formulario", new ConsultaFormulario(
                        List.of(opcion(huerta), opcion(ceramica)), "", null, List.of(), false)));
    }

    @Test
    @UseCase(id = "UC-004", businessRules = { "BR-001", "BR-002" })
    void muestraLosInscriptosVigentesDelTallerElegido() throws Exception {
        Taller huerta = tallerAbierto(NOMBRE_TALLER);
        Taller ceramica = tallerAbierto("Taller de cerámica");
        inscribirVigente(huerta, "Ana Perez", "12345678");
        inscribirVigente(huerta, "Beto Gomez", "22222222");
        inscribirCancelada(huerta, "Carla Diaz", "33333333");
        inscribirVigente(ceramica, "Diego Sosa", "44444444");

        mockMvc.perform(get("/talleres").param("tallerId", huerta.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("consultar/inscriptos"))
                // BR-001: la cancelada no aparece; solo las vigentes del taller elegido.
                .andExpect(model().attribute("formulario", new ConsultaFormulario(
                        List.of(opcion(huerta), opcion(ceramica)), huerta.getId().toString(), NOMBRE_TALLER,
                        List.of(new InscriptoOpcion("Ana Perez", "12345678"),
                                new InscriptoOpcion("Beto Gomez", "22222222")),
                        true)))
                // BR-002: de cada inscripto se muestran el nombre y el documento.
                .andExpect(content().string(containsString("Ana Perez")))
                .andExpect(content().string(containsString("12345678")))
                .andExpect(content().string(containsString("Beto Gomez")))
                .andExpect(content().string(containsString("22222222")))
                .andExpect(content().string(not(containsString("Carla Diaz"))))
                .andExpect(content().string(not(containsString("Diego Sosa"))));

        // La consulta no crea, modifica ni elimina datos.
        assertEquals(2, talleres.count());
        assertEquals(4, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A1: Taller sin inscriptos vigentes", businessRules = "BR-001")
    void avisaCuandoElTallerNoTieneInscriptosVigentes() throws Exception {
        Taller huerta = tallerAbierto(NOMBRE_TALLER);
        inscribirCancelada(huerta, "Carla Diaz", "33333333");

        mockMvc.perform(get("/talleres").param("tallerId", huerta.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("consultar/inscriptos"))
                .andExpect(model().attribute("formulario", new ConsultaFormulario(
                        List.of(opcion(huerta)), huerta.getId().toString(), NOMBRE_TALLER, List.of(), true)))
                // El sistema avisa en español que no hay inscriptos vigentes.
                .andExpect(content().string(containsString(MENSAJE_SIN_INSCRIPTOS)))
                .andExpect(content().string(not(containsString("Carla Diaz"))));

        assertEquals(1, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A2: El bedel abandona la consulta")
    void abandonarLaConsultaNoCambiaNingunDato() throws Exception {
        Taller huerta = tallerAbierto(NOMBRE_TALLER);
        inscribirVigente(huerta, "Ana Perez", "12345678");

        mockMvc.perform(get("/talleres"))
                .andExpect(status().isOk())
                .andExpect(view().name("consultar/inscriptos"));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("inicio/principal"));

        // Abandonar descarta la consulta: nada se crea, modifica ni elimina.
        assertEquals(1, talleres.count());
        assertEquals(1, inscripciones.count());

        // Al volver, no hay taller elegido ni inscriptos mostrados.
        mockMvc.perform(get("/talleres"))
                .andExpect(status().isOk())
                .andExpect(view().name("consultar/inscriptos"))
                .andExpect(model().attribute("formulario", new ConsultaFormulario(
                        List.of(opcion(huerta)), "", null, List.of(), false)));
    }

    private static TallerOpcion opcion(Taller taller) {
        return new TallerOpcion(taller.getId(), taller.getNombre());
    }
}
