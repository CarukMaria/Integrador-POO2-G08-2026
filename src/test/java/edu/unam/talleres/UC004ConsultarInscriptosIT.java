package edu.unam.talleres;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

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
import edu.unam.talleres.repositorio.InscripcionRepository;
import edu.unam.talleres.repositorio.TallerRepository;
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

/**
 * Prueba de navegador de UC-004: el flujo principal y cada flujo alternativo
 * visible en la pantalla de consulta de inscriptos.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UC004ConsultarInscriptosIT {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    private static final Instant INSTANTE = Instant.parse("2026-12-16T15:00:00Z");

    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");

    private static final LocalDate HOY = LocalDate.of(2026, 12, 16);

    private static final String MENSAJE_ALTA = "Taller dado de alta.";

    private static final String MENSAJE_INSCRIPCION = "Participante inscripto.";

    private static final String MENSAJE_CANCELACION = "Inscripción cancelada.";

    private static final String MENSAJE_SIN_INSCRIPTOS = "El taller no tiene inscriptos vigentes.";

    private static final String NOMBRE_TALLER = "Taller de huerta";

    private static final String OTRO_TALLER = "Taller de cerámica";

    private static final String OPCION_CANCELACION = NOMBRE_TALLER + " - Carla Diaz - 33333333";

    private static Playwright playwright;

    private static Browser navegador;

    @LocalServerPort
    private int puerto;

    @Autowired
    private TallerRepository talleres;

    @Autowired
    private InscripcionRepository inscripciones;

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

    /**
     * Precondición de UC-004: existe al menos un taller, dado de alta por el
     * mismo actor con la pantalla de UC-001.
     */
    private void darDeAltaUnTaller(String nombre, int cupo) {
        pagina.navigate(url("/"));
        pagina.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Dar de alta un taller")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Dar de alta un taller"))).isVisible();

        pagina.getByLabel("Nombre").fill(nombre);
        pagina.getByLabel("Fecha de inicio del taller").fill(HOY.plusDays(7).format(FORMATO));
        pagina.getByLabel("Fecha límite de inscripción").fill(HOY.plusDays(5).format(FORMATO));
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

    private void inscribir(String taller, String nombre, String documento) {
        pagina.getByLabel("Taller").selectOption(new SelectOption().setLabel(taller));
        pagina.getByLabel("Nombre").fill(nombre);
        pagina.getByLabel("Documento").fill(documento);
        pagina.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Inscribir")).click();
    }

    private void inscribirVigente(String taller, String nombre, String documento) {
        abrirLaInscripcion();
        inscribir(taller, nombre, documento);
        assertThat(pagina.getByText(MENSAJE_INSCRIPCION)).isVisible();
    }

    private void abrirLaCancelacion() {
        pagina.navigate(url("/"));
        pagina.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Cancelar una inscripción")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Cancelar una inscripción"))).isVisible();
    }

    private void cancelar(String opcion) {
        pagina.getByLabel("Inscripción").selectOption(new SelectOption().setLabel(opcion));
        pagina.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Cancelar")).click();
        assertThat(pagina.getByText(MENSAJE_CANCELACION)).isVisible();
    }

    /** Step 1 y 2: el bedel solicita consultar y el sistema muestra los talleres. */
    private void abrirLaConsulta() {
        pagina.navigate(url("/"));
        pagina.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Consultar inscriptos")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Consultar inscriptos"))).isVisible();
    }

    /** Step 3: el bedel elige el taller y pide la consulta. */
    private void consultar(String taller) {
        pagina.getByLabel("Taller").selectOption(new SelectOption().setLabel(taller));
        pagina.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Consultar")).click();
    }

    private long vigentes() {
        return inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.VIGENTE).size();
    }

    private long canceladas() {
        return inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.CANCELADA).size();
    }

    @Test
    @UseCase(id = "UC-004", businessRules = { "BR-001", "BR-002" })
    void muestraLosInscriptosVigentesDelTallerElegido() {
        darDeAltaUnTaller(NOMBRE_TALLER, 10);
        darDeAltaUnTaller(OTRO_TALLER, 10);
        inscribirVigente(NOMBRE_TALLER, "Ana Perez", "12345678");
        inscribirVigente(NOMBRE_TALLER, "Beto Gomez", "22222222");
        inscribirVigente(NOMBRE_TALLER, "Carla Diaz", "33333333");
        inscribirVigente(OTRO_TALLER, "Diego Sosa", "44444444");

        // Carla ya fue cancelada: no debe aparecer en la consulta.
        abrirLaCancelacion();
        cancelar(OPCION_CANCELACION);

        // Step 1 y 2: el sistema muestra los talleres.
        abrirLaConsulta();
        assertThat(pagina.getByLabel("Taller").locator("option")).hasCount(2);
        assertThat(pagina.getByLabel("Taller").locator("option").first()).hasText(NOMBRE_TALLER);
        assertThat(pagina.getByLabel("Taller").locator("option").last()).hasText(OTRO_TALLER);

        // Step 3: el bedel elige el taller de huerta.
        consultar(NOMBRE_TALLER);

        // Step 4: se muestran solo los inscriptos vigentes de ese taller, con nombre y documento.
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Inscriptos de " + NOMBRE_TALLER))).isVisible();
        assertThat(pagina.getByRole(AriaRole.TABLE).locator("tbody tr")).hasCount(2);
        assertThat(pagina.getByRole(AriaRole.CELL,
                new Page.GetByRoleOptions().setName("Ana Perez"))).isVisible();
        assertThat(pagina.getByRole(AriaRole.CELL,
                new Page.GetByRoleOptions().setName("12345678"))).isVisible();
        assertThat(pagina.getByRole(AriaRole.CELL,
                new Page.GetByRoleOptions().setName("Beto Gomez"))).isVisible();
        assertThat(pagina.getByRole(AriaRole.CELL,
                new Page.GetByRoleOptions().setName("22222222"))).isVisible();
        // BR-001: la cancelada no aparece; tampoco los inscriptos de otro taller.
        assertThat(pagina.getByText("Carla Diaz")).isHidden();
        assertThat(pagina.getByText("Diego Sosa")).isHidden();

        // La consulta no crea, modifica ni elimina datos.
        assertEquals(2, talleres.count());
        assertEquals(4, inscripciones.count());
        assertEquals(3, vigentes());
        assertEquals(1, canceladas());
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A1: Taller sin inscriptos vigentes", businessRules = "BR-001")
    void avisaCuandoElTallerNoTieneInscriptosVigentes() {
        darDeAltaUnTaller(NOMBRE_TALLER, 10);
        inscribirVigente(NOMBRE_TALLER, "Carla Diaz", "33333333");

        abrirLaCancelacion();
        cancelar(OPCION_CANCELACION);

        // Step 3: el bedel elige el taller cuyas inscripciones están todas canceladas.
        abrirLaConsulta();
        consultar(NOMBRE_TALLER);

        // Step 4: el sistema avisa en español que no hay inscriptos vigentes.
        assertThat(pagina.getByText(MENSAJE_SIN_INSCRIPTOS)).isVisible();
        assertThat(pagina.getByRole(AriaRole.TABLE)).hasCount(0);
        assertThat(pagina.getByText("Carla Diaz")).isHidden();

        assertEquals(1, inscripciones.count());
        assertEquals(0, vigentes());
        assertEquals(1, canceladas());
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A2: El bedel abandona la consulta")
    void abandonarLaConsultaNoCambiaNingunDato() {
        darDeAltaUnTaller(NOMBRE_TALLER, 10);
        inscribirVigente(NOMBRE_TALLER, "Ana Perez", "12345678");

        // Step 3: el bedel abre la consulta pero decide no consultar ningún taller.
        abrirLaConsulta();
        pagina.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Inicio")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Inscripción a talleres"))).isVisible();

        // La consulta se descartó: nada se crea, modifica ni elimina.
        assertEquals(1, talleres.count());
        assertEquals(1, inscripciones.count());
        assertEquals(1, vigentes());

        // Al volver, no hay taller elegido ni inscriptos mostrados.
        abrirLaConsulta();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Inscriptos de " + NOMBRE_TALLER))).isHidden();
        assertThat(pagina.getByRole(AriaRole.TABLE)).hasCount(0);
        assertThat(pagina.getByText("Ana Perez")).isHidden();
        assertEquals(1, inscripciones.count());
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
