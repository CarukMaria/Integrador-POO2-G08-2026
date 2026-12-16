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
 * Prueba de navegador de UC-003: el flujo principal y cada flujo alternativo
 * visible en la pantalla de cancelación de una inscripción.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UC003CancelarUnaInscripcionIT {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    private static final Instant INSTANTE = Instant.parse("2026-12-16T15:00:00Z");

    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");

    private static final LocalDate HOY = LocalDate.of(2026, 12, 16);

    private static final String MENSAJE_ALTA = "Taller dado de alta.";

    private static final String MENSAJE_INSCRIPCION = "Participante inscripto.";

    private static final String MENSAJE_CANCELACION = "Inscripción cancelada.";

    private static final String ERROR_NO_VIGENTE = "La inscripción ya no está vigente.";

    private static final String NOMBRE_TALLER = "Taller de huerta";

    private static final String OPCION_ANA = NOMBRE_TALLER + " - Ana Perez - 12345678";

    private static final String OPCION_BETO = NOMBRE_TALLER + " - Beto Gomez - 22222222";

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
     * Precondición de UC-003: existe al menos una inscripción vigente, dada de
     * alta por el mismo actor con las pantallas de UC-001 y UC-002.
     */
    private void darDeAltaUnTaller(int cupo) {
        pagina.navigate(url("/"));
        pagina.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Dar de alta un taller")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Dar de alta un taller"))).isVisible();

        pagina.getByLabel("Nombre").fill(NOMBRE_TALLER);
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

    private void inscribir(String nombre, String documento) {
        pagina.getByLabel("Taller").selectOption(new SelectOption().setLabel(NOMBRE_TALLER));
        pagina.getByLabel("Nombre").fill(nombre);
        pagina.getByLabel("Documento").fill(documento);
        pagina.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Inscribir")).click();
    }

    private void inscribirVigente(String nombre, String documento) {
        abrirLaInscripcion();
        inscribir(nombre, documento);
        assertThat(pagina.getByText(MENSAJE_INSCRIPCION)).isVisible();
    }

    private void abrirLaCancelacion() {
        pagina.navigate(url("/"));
        pagina.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Cancelar una inscripción")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Cancelar una inscripción"))).isVisible();
    }

    private void cancelar(Page pantalla, String opcion) {
        pantalla.getByLabel("Inscripción").selectOption(new SelectOption().setLabel(opcion));
        pantalla.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Cancelar")).click();
    }

    private long vigentes() {
        return inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.VIGENTE).size();
    }

    private long canceladas() {
        return inscripciones.findByEstadoOrderByIdAsc(EstadoInscripcion.CANCELADA).size();
    }

    @Test
    @UseCase(id = "UC-003")
    void muestraLasInscripcionesVigentesConSuTallerNombreYDocumento() {
        darDeAltaUnTaller(10);
        inscribirVigente("Ana Perez", "12345678");
        inscribirVigente("Beto Gomez", "22222222");

        // Beto ya fue cancelado: no se ofrece para cancelar.
        abrirLaCancelacion();
        cancelar(pagina, OPCION_BETO);
        assertThat(pagina.getByText(MENSAJE_CANCELACION)).isVisible();

        // Step 2: solo se listan las vigentes, con taller, nombre y documento.
        assertThat(pagina.getByLabel("Inscripción").locator("option")).hasCount(1);
        assertThat(pagina.getByLabel("Inscripción").locator("option")).hasText(OPCION_ANA);
        assertThat(pagina.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Cancelar"))).isEnabled();
    }

    @Test
    @UseCase(id = "UC-003", businessRules = { "BR-001", "BR-002" })
    void cancelaLaInscripcionElegida() {
        darDeAltaUnTaller(10);
        inscribirVigente("Ana Perez", "12345678");
        abrirLaCancelacion();

        // Step 3: el bedel elige la inscripción y confirma la cancelación.
        cancelar(pagina, OPCION_ANA);

        // Step 4: el sistema deja la inscripción cancelada y confirma.
        assertThat(pagina.getByText(MENSAJE_CANCELACION)).isVisible();
        assertThat(pagina.getByText("No hay inscripciones vigentes.")).isVisible();
        assertEquals(0, vigentes());
        // BR-002: la inscripción no se borra, se conserva como constancia.
        assertEquals(1, inscripciones.count());
        assertEquals(1, canceladas());
    }

    @Test
    @UseCase(id = "UC-003", businessRules = "BR-003")
    void elLugarVuelveAlCupoDelTaller() {
        darDeAltaUnTaller(1);
        inscribirVigente("Ana Perez", "12345678");
        abrirLaCancelacion();

        cancelar(pagina, OPCION_ANA);
        assertThat(pagina.getByText(MENSAJE_CANCELACION)).isVisible();

        // El cupo estaba completo; tras la cancelación vuelve a haber un lugar.
        abrirLaInscripcion();
        inscribir("Beto Gomez", "22222222");
        assertThat(pagina.getByText(MENSAJE_INSCRIPCION)).isVisible();
        assertEquals(2, inscripciones.count());
        assertEquals(1, canceladas());
        assertEquals(1, vigentes());
    }

    @Test
    @UseCase(id = "UC-003", scenario = "A1: La inscripción ya no está vigente", businessRules = "BR-001")
    void avisaCuandoLaInscripcionYaNoEstaVigenteAlConfirmar() {
        darDeAltaUnTaller(10);
        inscribirVigente("Ana Perez", "12345678");
        abrirLaCancelacion();

        // Una segunda pestaña conserva el listado anterior a la cancelación.
        Page desactualizada = contexto.newPage();
        desactualizada.navigate(url("/inscripciones/cancelar"));
        assertThat(desactualizada.getByLabel("Inscripción").locator("option")).hasText(OPCION_ANA);

        cancelar(pagina, OPCION_ANA);
        assertThat(pagina.getByText(MENSAJE_CANCELACION)).isVisible();

        // Step 4: al confirmar desde el listado viejo, la inscripción ya no está vigente.
        cancelar(desactualizada, OPCION_ANA);

        assertThat(desactualizada.getByText(ERROR_NO_VIGENTE)).isVisible();
        // Las inscripciones vigentes siguen vigentes; ninguna cambia de estado.
        assertEquals(1, inscripciones.count());
        assertEquals(0, vigentes());
        assertEquals(1, canceladas());
    }

    @Test
    @UseCase(id = "UC-003", scenario = "A2: El bedel abandona la cancelación")
    void abandonarLaCancelacionNoCambiaNingunEstado() {
        darDeAltaUnTaller(10);
        inscribirVigente("Ana Perez", "12345678");
        abrirLaCancelacion();

        // Step 3: el bedel elige la inscripción pero decide no cancelar.
        pagina.getByLabel("Inscripción").selectOption(new SelectOption().setLabel(OPCION_ANA));

        pagina.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Inicio")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Inscripción a talleres"))).isVisible();

        // Al volver, la inscripción se sigue ofreciendo y sigue vigente.
        abrirLaCancelacion();
        assertThat(pagina.getByLabel("Inscripción").locator("option")).hasText(OPCION_ANA);
        assertEquals(1, inscripciones.count());
        assertEquals(1, vigentes());
        assertEquals(0, canceladas());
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
