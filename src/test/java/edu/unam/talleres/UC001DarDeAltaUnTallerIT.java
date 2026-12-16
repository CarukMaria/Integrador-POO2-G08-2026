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

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UC001DarDeAltaUnTallerIT {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    private static final String MENSAJE_ALTA = "Taller dado de alta.";

    private static final String ERROR_NOMBRE = "El nombre es obligatorio.";

    private static final String ERROR_FECHA_FORMATO = "La fecha se carga con formato dd/mm/aaaa.";

    private static final String ERROR_ORDEN_FECHAS = "Las fechas no cumplen el orden requerido.";

    private static final String ERROR_CUPO =
            "El cupo debe ser un número entero mayor que cero y menor o igual a cien.";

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

    private void abrirElAlta() {
        pagina.navigate(url("/"));
        pagina.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Dar de alta un taller")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Dar de alta un taller"))).isVisible();
    }

    private void confirmarElAlta() {
        pagina.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Dar de alta")).click();
    }

    private static String fecha(LocalDate valor) {
        return valor.format(FORMATO);
    }

    @Test
    @UseCase(id = "UC-001")
    void muestraElFormularioDeAlta() {
        abrirElAlta();

        assertThat(pagina.getByLabel("Nombre")).isEmpty();
        assertThat(pagina.getByLabel("Fecha de inicio del taller")).isEmpty();
        assertThat(pagina.getByLabel("Fecha límite de inscripción")).isEmpty();
        assertThat(pagina.getByLabel("Cupo")).isEmpty();
        assertThat(pagina.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Dar de alta"))).isEnabled();
    }

    @Test
    @UseCase(id = "UC-001", businessRules = "BR-003")
    void daDeAltaElTallerAbierto() {
        abrirElAlta();

        pagina.getByLabel("Nombre").fill("Taller de huerta");
        pagina.getByLabel("Fecha de inicio del taller").fill(fecha(INICIO));
        pagina.getByLabel("Fecha límite de inscripción").fill(fecha(LIMITE));
        pagina.getByLabel("Cupo").fill("10");
        confirmarElAlta();

        assertThat(pagina.getByText(MENSAJE_ALTA)).isVisible();
        assertEquals(1, talleres.count());
        assertEquals(INICIO, talleres.findAll().get(0).getFechaInicio());
        assertEquals(LIMITE, talleres.findAll().get(0).getFechaLimiteInscripcion());
        assertEquals(HOY, talleres.findAll().get(0).getFechaAlta());

        assertThat(pagina.getByLabel("Nombre")).isEmpty();
        assertThat(pagina.getByLabel("Fecha de inicio del taller")).isEmpty();
        assertThat(pagina.getByLabel("Fecha límite de inscripción")).isEmpty();
        assertThat(pagina.getByLabel("Cupo")).isEmpty();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-001")
    void rechazaElNombreFaltanteSinPerderLosDatos() {
        abrirElAlta();

        String inicio = fecha(INICIO);
        String limite = fecha(LIMITE);
        pagina.getByLabel("Fecha de inicio del taller").fill(inicio);
        pagina.getByLabel("Fecha límite de inscripción").fill(limite);
        pagina.getByLabel("Cupo").fill("10");
        confirmarElAlta();

        assertThat(pagina.getByText(ERROR_NOMBRE)).isVisible();
        assertThat(pagina.getByLabel("Fecha de inicio del taller")).hasValue(inicio);
        assertThat(pagina.getByLabel("Fecha límite de inscripción")).hasValue(limite);
        assertThat(pagina.getByLabel("Cupo")).hasValue("10");
        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-001")
    void rechazaLaFechaConFormatoInvalidoSinPerderLosDatos() {
        abrirElAlta();

        pagina.getByLabel("Nombre").fill("Taller de huerta");
        pagina.getByLabel("Fecha de inicio del taller").fill("32/13/2026");
        pagina.getByLabel("Fecha límite de inscripción").fill(fecha(LIMITE));
        pagina.getByLabel("Cupo").fill("10");
        confirmarElAlta();

        assertThat(pagina.getByText(ERROR_FECHA_FORMATO)).isVisible();
        assertThat(pagina.getByLabel("Nombre")).hasValue("Taller de huerta");
        assertThat(pagina.getByLabel("Fecha de inicio del taller")).hasValue("32/13/2026");
        assertThat(pagina.getByLabel("Fecha límite de inscripción")).hasValue(fecha(LIMITE));
        assertThat(pagina.getByLabel("Cupo")).hasValue("10");
        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A2: Fechas fuera de orden", businessRules = "BR-003")
    void rechazaFechasFueraDeOrdenSinPerderLosDatos() {
        abrirElAlta();

        String inicio = fecha(INICIO);
        pagina.getByLabel("Nombre").fill("Taller de huerta");
        pagina.getByLabel("Fecha de inicio del taller").fill(inicio);
        pagina.getByLabel("Fecha límite de inscripción").fill(fecha(HOY));
        pagina.getByLabel("Cupo").fill("10");
        confirmarElAlta();

        assertThat(pagina.getByText(ERROR_ORDEN_FECHAS)).isVisible();
        assertThat(pagina.getByLabel("Nombre")).hasValue("Taller de huerta");
        assertThat(pagina.getByLabel("Fecha de inicio del taller")).hasValue(inicio);
        assertThat(pagina.getByLabel("Cupo")).hasValue("10");
        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-004")
    void rechazaElCupoFueraDeRangoSinPerderLosDatos() {
        abrirElAlta();

        String inicio = fecha(INICIO);
        String limite = fecha(LIMITE);
        pagina.getByLabel("Nombre").fill("Taller de huerta");
        pagina.getByLabel("Fecha de inicio del taller").fill(inicio);
        pagina.getByLabel("Fecha límite de inscripción").fill(limite);
        pagina.getByLabel("Cupo").fill("101");
        confirmarElAlta();

        assertThat(pagina.getByText(ERROR_CUPO)).isVisible();
        assertThat(pagina.getByLabel("Nombre")).hasValue("Taller de huerta");
        assertThat(pagina.getByLabel("Fecha de inicio del taller")).hasValue(inicio);
        assertThat(pagina.getByLabel("Fecha límite de inscripción")).hasValue(limite);
        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A3: El bedel abandona el alta")
    void abandonarElAltaDescartaLosDatos() {
        abrirElAlta();

        pagina.getByLabel("Nombre").fill("Taller de huerta");
        pagina.getByLabel("Fecha de inicio del taller").fill(fecha(INICIO));
        pagina.getByLabel("Fecha límite de inscripción").fill(fecha(LIMITE));
        pagina.getByLabel("Cupo").fill("10");

        pagina.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Inicio")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Inscripción a talleres"))).isVisible();

        pagina.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Dar de alta un taller")).click();
        assertThat(pagina.getByLabel("Nombre")).isEmpty();
        assertThat(pagina.getByLabel("Fecha de inicio del taller")).isEmpty();
        assertThat(pagina.getByLabel("Fecha límite de inscripción")).isEmpty();
        assertThat(pagina.getByLabel("Cupo")).isEmpty();
        assertEquals(0, talleres.count());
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
