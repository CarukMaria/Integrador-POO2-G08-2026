package edu.unam.talleres;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
import edu.unam.talleres.modelo.Taller;
import edu.unam.talleres.modelo.TallerException;
import edu.unam.talleres.repositorio.InscripcionRepository;
import edu.unam.talleres.repositorio.TallerRepository;
import edu.unam.talleres.servicio.CierreService;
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

/**
 * Prueba de navegador de UC-005: el flujo principal y cada flujo alternativo
 * visible en la pantalla de cierre de inscripciones de un taller.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UC005CerrarLasInscripcionesDeUnTallerIT {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    private static final Instant INSTANTE = Instant.parse("2026-12-16T15:00:00Z");

    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");

    private static final LocalDate HOY = LocalDate.of(2026, 12, 16);

    private static final LocalDate INICIO = HOY.plusDays(7);

    private static final LocalDate LIMITE = HOY.plusDays(5);

    private static final String MENSAJE_ALTA = "Taller dado de alta.";

    private static final String MENSAJE_INSCRIPCION = "Participante inscripto.";

    private static final String MENSAJE_CIERRE = "Inscripciones cerradas.";

    private static final String SIN_TALLERES = "No hay talleres con inscripción abierta.";

    private static final String YA_CERRADA = "La inscripción del taller ya está cerrada.";

    private static final String TALLER_CAMBIO = "El taller cambió y el cierre no quedó hecho.";

    private static final String NOMBRE_TALLER = "Taller de huerta";

    private static final String OTRO_TALLER = "Taller de cerámica";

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
    private CierreService servicioCierres;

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

    private void darDeAltaUnTaller(String nombre, int cupo) {
        pagina.navigate(url("/"));
        pagina.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Dar de alta un taller")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Dar de alta un taller"))).isVisible();

        pagina.getByLabel("Nombre").fill(nombre);
        pagina.getByLabel("Fecha de inicio del taller").fill(INICIO.format(FORMATO));
        pagina.getByLabel("Fecha límite de inscripción").fill(LIMITE.format(FORMATO));
        pagina.getByLabel("Cupo").fill(String.valueOf(cupo));
        pagina.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Dar de alta")).click();

        assertThat(pagina.getByText(MENSAJE_ALTA)).isVisible();
    }

    private void abrirLaInscripcion(Page pantalla) {
        pantalla.navigate(url("/"));
        pantalla.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Inscribir un participante")).click();
        assertThat(pantalla.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Inscribir un participante"))).isVisible();
    }

    private void inscribirVigente(Page pantalla, String taller, String nombre, String documento) {
        abrirLaInscripcion(pantalla);
        pantalla.getByLabel("Taller").selectOption(new SelectOption().setLabel(taller));
        pantalla.getByLabel("Nombre").fill(nombre);
        pantalla.getByLabel("Documento").fill(documento);
        pantalla.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Inscribir")).click();
        assertThat(pantalla.getByText(MENSAJE_INSCRIPCION)).isVisible();
    }

    /** Step 1 y 2: el bedel solicita cerrar y el sistema muestra los talleres abiertos. */
    private void abrirElCierre(Page pantalla) {
        pantalla.navigate(url("/"));
        pantalla.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Cerrar las inscripciones de un taller")).click();
        assertThat(pantalla.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Cerrar las inscripciones de un taller"))).isVisible();
    }

    /** Step 3: el bedel elige el taller y confirma el cierre de sus inscripciones. */
    private void confirmarCierre(Page pantalla, String taller) {
        pantalla.getByLabel("Taller").selectOption(new SelectOption().setLabel(taller));
        pantalla.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Cerrar inscripciones")).click();
    }

    private Taller taller(String nombre) {
        return talleres.findAllByOrderByIdAsc().stream()
                .filter(taller -> taller.getNombre().equals(nombre))
                .findFirst()
                .orElseThrow();
    }

    private long vigentes() {
        return inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.VIGENTE).size();
    }

    @Test
    @UseCase(id = "UC-005", businessRules = { "BR-001", "BR-002", "BR-003" })
    void cierraLasInscripcionesDelTallerElegidoConservandoInscripcionesYCupo() {
        darDeAltaUnTaller(NOMBRE_TALLER, 10);
        darDeAltaUnTaller(OTRO_TALLER, 5);
        inscribirVigente(pagina, NOMBRE_TALLER, "Ana Perez", "12345678");

        // Step 1 y 2: se muestran los talleres con inscripción abierta.
        abrirElCierre(pagina);
        assertThat(pagina.getByLabel("Taller").locator("option")).hasCount(2);
        assertThat(pagina.getByLabel("Taller").locator("option").first()).hasText(NOMBRE_TALLER);
        assertThat(pagina.getByLabel("Taller").locator("option").last()).hasText(OTRO_TALLER);

        // Step 3: el bedel elige el taller y confirma el cierre.
        confirmarCierre(pagina, NOMBRE_TALLER);

        // Step 4 y 5: el taller queda cerrado y el sistema confirma.
        assertThat(pagina.getByText(MENSAJE_CIERRE)).isVisible();
        // BR-001 y BR-002: el taller cerrado ya no se ofrece para cerrar.
        assertThat(pagina.getByLabel("Taller").locator("option")).hasCount(1);
        assertThat(pagina.getByLabel("Taller").locator("option")).hasText(OTRO_TALLER);

        assertTrue(taller(NOMBRE_TALLER).isInscripcionesCerradas());
        assertFalse(taller(OTRO_TALLER).isInscripcionesCerradas());
        // BR-003: el cupo no cambia y las inscripciones vigentes se conservan.
        assertEquals(10, taller(NOMBRE_TALLER).getCupo());
        assertEquals(1, inscripciones.count());
        assertEquals(1, vigentes());
        assertEquals("Ana Perez", inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.VIGENTE)
                .getFirst().getNombre());

        // BR-002: el taller cerrado tampoco se ofrece para inscribir participantes.
        abrirLaInscripcion(pagina);
        assertThat(pagina.getByLabel("Taller").locator("option")).hasCount(1);
        assertThat(pagina.getByLabel("Taller").locator("option")).hasText(OTRO_TALLER);
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A1: No hay talleres con inscripción abierta", businessRules = "BR-001")
    void avisaCuandoNoHayTalleresConInscripcionAbierta() {
        talleres.save(new Taller(NOMBRE_TALLER, INICIO, HOY.minusDays(1), HOY.minusDays(2), 10));
        Taller cerrado = new Taller(OTRO_TALLER, INICIO, LIMITE, HOY, 10);
        cerrado.cerrarInscripciones(HOY);
        talleres.save(cerrado);

        abrirElCierre(pagina);

        // El sistema avisa en español y no ofrece formulario.
        assertThat(pagina.getByText(SIN_TALLERES)).isVisible();
        assertThat(pagina.getByLabel("Taller")).hasCount(0);
        assertThat(pagina.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Cerrar inscripciones"))).hasCount(0);
        assertEquals(2, talleres.count());
        assertFalse(taller(NOMBRE_TALLER).isInscripcionesCerradas());
        assertTrue(taller(OTRO_TALLER).isInscripcionesCerradas());
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A2: El bedel abandona el cierre")
    void abandonarElCierreNoCambiaNingunTaller() {
        darDeAltaUnTaller(NOMBRE_TALLER, 10);
        inscribirVigente(pagina, NOMBRE_TALLER, "Ana Perez", "12345678");
        abrirElCierre(pagina);

        // Step 3: el bedel elige el taller pero decide abandonar.
        pagina.getByLabel("Taller").selectOption(new SelectOption().setLabel(NOMBRE_TALLER));
        pagina.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Inicio")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Inscripción a talleres"))).isVisible();

        // El cierre se descartó: nada cambia y el taller se sigue ofreciendo.
        assertFalse(taller(NOMBRE_TALLER).isInscripcionesCerradas());
        assertEquals(10, taller(NOMBRE_TALLER).getCupo());
        assertEquals(1, inscripciones.count());
        assertEquals(1, vigentes());
        abrirElCierre(pagina);
        assertThat(pagina.getByLabel("Taller").locator("option")).hasCount(1);
        assertThat(pagina.getByLabel("Taller").locator("option")).hasText(NOMBRE_TALLER);
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A3: El taller ya no tiene inscripción abierta", businessRules = "BR-001")
    void avisaCuandoOtroCierreDejoElTallerSinInscripcionAbierta() {
        darDeAltaUnTaller(NOMBRE_TALLER, 10);
        abrirElCierre(pagina);

        // Una segunda pestaña conserva el listado anterior al cierre.
        Page desactualizada = contexto.newPage();
        desactualizada.navigate(url("/talleres/cerrar"));
        assertThat(desactualizada.getByLabel("Taller").locator("option")).hasText(NOMBRE_TALLER);

        confirmarCierre(pagina, NOMBRE_TALLER);
        assertThat(pagina.getByText(MENSAJE_CIERRE)).isVisible();

        // Step 4: al confirmar desde el listado viejo, ya está cerrada.
        confirmarCierre(desactualizada, NOMBRE_TALLER);

        assertThat(desactualizada.getByText(YA_CERRADA)).isVisible();
        assertTrue(taller(NOMBRE_TALLER).isInscripcionesCerradas());
        assertEquals(1, talleres.count());
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A3: El taller ya no tiene inscripción abierta", businessRules = "BR-001")
    void avisaCuandoPasoLaFechaLimiteAlConfirmar() {
        darDeAltaUnTaller(NOMBRE_TALLER, 10);
        abrirElCierre(pagina);

        Page desactualizada = contexto.newPage();
        desactualizada.navigate(url("/talleres/cerrar"));
        assertThat(desactualizada.getByLabel("Taller").locator("option")).hasText(NOMBRE_TALLER);

        // El taller quedó con la fecha límite vencida antes de confirmar.
        long id = taller(NOMBRE_TALLER).getId();
        jdbc.update("update taller set fecha_alta = ?, fecha_limite_inscripcion = ? where id = ?",
                Date.valueOf(HOY.minusDays(2)), Date.valueOf(HOY.minusDays(1)), id);

        // Step 4: al confirmar desde el listado viejo, la inscripción ya está cerrada.
        confirmarCierre(desactualizada, NOMBRE_TALLER);

        assertThat(desactualizada.getByText(YA_CERRADA)).isVisible();
        assertThat(desactualizada.getByText(SIN_TALLERES)).isVisible();
        // Ningún taller cambia de estado por el intento rechazado.
        assertFalse(taller(NOMBRE_TALLER).isInscripcionesCerradas());
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A4: El taller cambió durante la confirmación")
    void avisaCuandoElTallerCambioDuranteLaConfirmacion() {
        darDeAltaUnTaller(NOMBRE_TALLER, 10);
        inscribirVigente(pagina, NOMBRE_TALLER, "Ana Perez", "12345678");
        abrirElCierre(pagina);

        Taller taller = taller(NOMBRE_TALLER);
        doThrow(new TallerException(TALLER_CAMBIO))
                .when(servicioCierres).cerrar(eq(taller.getId()));

        // Step 4: el sistema avisa en español que el cierre no quedó hecho.
        confirmarCierre(pagina, NOMBRE_TALLER);

        assertThat(pagina.getByText(TALLER_CAMBIO)).isVisible();
        // El cierre no quedó hecho: el taller y sus inscripciones siguen intactos.
        assertFalse(taller(NOMBRE_TALLER).isInscripcionesCerradas());
        assertEquals(10, taller(NOMBRE_TALLER).getCupo());
        assertEquals(1, inscripciones.count());
        assertEquals(1, vigentes());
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
