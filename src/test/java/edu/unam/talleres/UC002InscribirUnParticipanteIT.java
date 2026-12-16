package edu.unam.talleres;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;

import java.sql.Date;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.SelectOption;
import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.Inscripcion;
import edu.unam.talleres.modelo.Taller;
import edu.unam.talleres.repositorio.InscripcionRepository;
import edu.unam.talleres.repositorio.TallerRepository;
import edu.unam.talleres.servicio.InscripcionService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UC002InscribirUnParticipanteIT {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    private static final String MENSAJE_ALTA = "Taller dado de alta.";

    private static final String MENSAJE_INSCRIPCION = "Participante inscripto.";

    private static final String MENSAJE_CIERRE = "Inscripciones cerradas.";

    private static final String NOMBRE_TALLER = "Taller de huerta";

    private static final String SIN_TALLERES = "No hay talleres con inscripción abierta.";

    private static final String ERROR_NOMBRE = "El nombre es obligatorio.";

    private static final String ERROR_DOCUMENTO = "El documento es obligatorio.";

    private static final String ERROR_CUPO_COMPLETO = "El taller ya no tiene lugar.";

    private static final String ERROR_INSCRIPCION_CERRADA = "La inscripción del taller ya cerró.";

    private static final String ERROR_DUPLICADO = "La persona ya está inscripta en el taller.";

    private static final String ERROR_TALLER_CAMBIADO = "El taller cambió y la inscripción no quedó hecha.";

    private static final Instant INSTANTE = Instant.parse("2026-12-16T15:00:00Z");

    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");

    private static final LocalDate HOY = LocalDate.of(2026, 12, 16);

    private static final LocalDate INICIO = HOY.plusDays(7);

    private static final LocalDate LIMITE = HOY.plusDays(5);

    private static Playwright playwright;

    private static Browser navegador;

    @LocalServerPort
    private int puerto;

    @Autowired
    private TallerRepository talleres;

    @Autowired
    private InscripcionRepository inscripciones;

    @Autowired
    private JdbcTemplate jdbc;

    @MockitoSpyBean
    private InscripcionService servicioInscripciones;

    private BrowserContext contexto;

    private Page pagina;

    @BeforeAll
    static void iniciarElNavegador() {
        playwright = Playwright.create();
        navegador = playwright.chromium().launch();
    }

    @AfterAll
    static void cerrarElNavegador() {
        if (navegador != null) {
            navegador.close();
        }
        if (playwright != null) {
            playwright.close();
        }
    }

    @BeforeEach
    void prepararLaPantalla() {
        inscripciones.deleteAll();
        talleres.deleteAll();
        contexto = navegador.newContext();
        pagina = contexto.newPage();
    }

    @AfterEach
    void cerrarLaPantalla() {
        if (contexto != null) {
            contexto.close();
        }
    }

    private String url(String ruta) {
        return "http://localhost:" + puerto + ruta;
    }

    private void darDeAltaUnTaller(int cupo) {
        pagina.navigate(url("/"));
        pagina.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Dar de alta un taller")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Dar de alta un taller"))).isVisible();

        pagina.getByLabel("Nombre").fill(NOMBRE_TALLER);
        pagina.getByLabel("Fecha de inicio del taller").fill(INICIO.format(FORMATO));
        pagina.getByLabel("Fecha límite de inscripción").fill(LIMITE.format(FORMATO));
        pagina.getByLabel("Cupo").fill(String.valueOf(cupo));
        pagina.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Dar de alta")).click();

        assertThat(pagina.getByText(MENSAJE_ALTA)).isVisible();
    }

    private void abrirLaInscripcion() {
        pagina.navigate(url("/"));
        pagina.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Inscribir un participante")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Inscribir un participante"))).isVisible();
    }

    private void inscribir(String nombre, String documento) {
        pagina.getByLabel("Taller").selectOption(new SelectOption().setLabel(NOMBRE_TALLER));
        pagina.getByLabel("Nombre").fill(nombre);
        pagina.getByLabel("Documento").fill(documento);
        pagina.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Inscribir")).click();
    }

    private Taller taller() {
        return talleres.findAllByOrderByIdAsc().get(0);
    }

    private long vigentes() {
        return inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.VIGENTE).size();
    }

    private Inscripcion unicaVigente() {
        return inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.VIGENTE).get(0);
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: No hay talleres con inscripción abierta")
    void avisaCuandoNoHayTalleresConInscripcionAbierta() {
        talleres.save(new Taller(NOMBRE_TALLER, INICIO, HOY.minusDays(1), HOY.minusDays(2), 10));
        abrirLaInscripcion();

        assertThat(pagina.getByText(SIN_TALLERES)).isVisible();
        assertThat(pagina.getByLabel("Taller")).hasCount(0);
        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002")
    void muestraElFormularioConLosTalleresDisponibles() {
        darDeAltaUnTaller(10);
        abrirLaInscripcion();

        assertThat(pagina.getByLabel("Taller").locator("option")).hasText(NOMBRE_TALLER);
        assertThat(pagina.getByLabel("Nombre")).isEmpty();
        assertThat(pagina.getByLabel("Documento")).isEmpty();
        assertThat(pagina.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Inscribir"))).isEnabled();
    }

    @Test
    @UseCase(id = "UC-002", businessRules = "BR-005")
    void inscribeAlParticipanteEnEstadoVigente() {
        darDeAltaUnTaller(10);
        abrirLaInscripcion();

        inscribir("  Ana Perez  ", " 12345678 ");

        assertThat(pagina.getByText(MENSAJE_INSCRIPCION)).isVisible();
        assertEquals(1, inscripciones.count());
        assertEquals(1, vigentes());
        assertEquals("Ana Perez", unicaVigente().getNombre());
        assertEquals("12345678", unicaVigente().getDocumento());

        assertThat(pagina.getByLabel("Nombre")).isEmpty();
        assertThat(pagina.getByLabel("Documento")).isEmpty();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Datos faltantes o inválidos", businessRules = "BR-001")
    void rechazaElNombreFaltanteSinPerderLosDatos() {
        darDeAltaUnTaller(10);
        abrirLaInscripcion();

        inscribir("", "12345678");

        assertThat(pagina.getByText(ERROR_NOMBRE)).isVisible();
        assertThat(pagina.getByLabel("Documento")).hasValue("12345678");
        assertThat(pagina.getByLabel("Taller")).hasValue(taller().getId().toString());
        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Datos faltantes o inválidos", businessRules = "BR-001")
    void rechazaElDocumentoFaltanteSinPerderLosDatos() {
        darDeAltaUnTaller(10);
        abrirLaInscripcion();

        inscribir("Ana Perez", "");

        assertThat(pagina.getByText(ERROR_DOCUMENTO)).isVisible();
        assertThat(pagina.getByLabel("Nombre")).hasValue("Ana Perez");
        assertThat(pagina.getByLabel("Taller")).hasValue(taller().getId().toString());
        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A4: La inscripción del taller ya cerró", businessRules = "BR-002")
    void avisaCuandoElBedelCierraLasInscripcionesAntesDeConfirmar() {
        darDeAltaUnTaller(10);
        abrirLaInscripcion();
        assertThat(pagina.getByLabel("Taller").locator("option")).hasText(NOMBRE_TALLER);

        // Una segunda pestaña conserva el listado anterior al cierre.
        Page desactualizada = contexto.newPage();
        desactualizada.navigate(url("/talleres/cerrar"));
        desactualizada.getByLabel("Taller").selectOption(new SelectOption().setLabel(NOMBRE_TALLER));
        desactualizada.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Cerrar inscripciones")).click();
        assertThat(desactualizada.getByText(MENSAJE_CIERRE)).isVisible();

        // Step 5: al confirmar desde el listado viejo, la inscripción ya cerró.
        inscribir("Ana Perez", "12345678");

        assertThat(pagina.getByText(ERROR_INSCRIPCION_CERRADA)).isVisible();
        assertThat(pagina.getByText(SIN_TALLERES)).isVisible();
        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A4: La inscripción del taller ya cerró", businessRules = "BR-002")
    void avisaCuandoPasoLaFechaLimiteAntesDeConfirmar() {
        darDeAltaUnTaller(10);
        abrirLaInscripcion();

        // El taller quedó con la fecha límite vencida antes de confirmar.
        jdbc.update("update taller set fecha_alta = ?, fecha_limite_inscripcion = ? where id = ?",
                Date.valueOf(HOY.minusDays(2)), Date.valueOf(HOY.minusDays(1)), taller().getId());

        // Step 5: al confirmar, la inscripción ya cerró.
        inscribir("Ana Perez", "12345678");

        assertThat(pagina.getByText(ERROR_INSCRIPCION_CERRADA)).isVisible();
        assertThat(pagina.getByText(SIN_TALLERES)).isVisible();
        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A5: Cupo completo", businessRules = "BR-003")
    void rechazaLaInscripcionCuandoElCupoEstaCompleto() {
        darDeAltaUnTaller(1);
        abrirLaInscripcion();

        inscribir("Ana Perez", "11111111");
        assertThat(pagina.getByText(MENSAJE_INSCRIPCION)).isVisible();

        inscribir("Beto Gomez", "22222222");

        assertThat(pagina.getByText(ERROR_CUPO_COMPLETO)).isVisible();
        assertEquals(1, inscripciones.count());
        assertEquals(1, vigentes());
        assertEquals("Ana Perez", unicaVigente().getNombre());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A6: Documento ya inscripto", businessRules = "BR-004")
    void rechazaElDocumentoYaInscripto() {
        darDeAltaUnTaller(10);
        abrirLaInscripcion();

        inscribir("Ana Perez", "12345678");
        assertThat(pagina.getByText(MENSAJE_INSCRIPCION)).isVisible();

        inscribir("Ana Perez", " 12345678 ");

        assertThat(pagina.getByText(ERROR_DUPLICADO)).isVisible();
        assertEquals(1, inscripciones.count());
        assertEquals(1, vigentes());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A7: El taller cambió durante la confirmación")
    void avisaCuandoElTallerCambioDuranteLaConfirmacion() {
        darDeAltaUnTaller(10);
        abrirLaInscripcion();
        doThrow(new edu.unam.talleres.modelo.InscripcionException(ERROR_TALLER_CAMBIADO))
                .when(servicioInscripciones).inscribir(eq(taller().getId()), anyString(), anyString());

        inscribir("Ana Perez", "12345678");

        assertThat(pagina.getByText(ERROR_TALLER_CAMBIADO)).isVisible();
        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A3: El bedel abandona la inscripción")
    void abandonarLaInscripcionDescartaLosDatos() {
        darDeAltaUnTaller(10);
        abrirLaInscripcion();

        pagina.getByLabel("Taller").selectOption(new SelectOption().setLabel(NOMBRE_TALLER));
        pagina.getByLabel("Nombre").fill("Ana Perez");
        pagina.getByLabel("Documento").fill("12345678");

        pagina.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Inicio")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Inscripción a talleres"))).isVisible();

        abrirLaInscripcion();
        assertThat(pagina.getByLabel("Nombre")).isEmpty();
        assertThat(pagina.getByLabel("Documento")).isEmpty();
        assertEquals(0, inscripciones.count());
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
