package edu.unam.talleres;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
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
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * Prueba de navegador de UC-001: el flujo principal y cada flujo alternativo
 * visible en la pantalla de alta de un taller.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UC001DarDeAltaUnTallerIT {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    private static final String MENSAJE_ALTA = "Taller dado de alta.";

    private static final String ERROR_NOMBRE = "El nombre es obligatorio.";

    private static final String ERROR_FECHA_FORMATO = "La fecha se carga con formato dd/mm/aaaa.";

    private static final String ERROR_FECHA_POSTERIOR = "La fecha debe ser posterior a la fecha actual.";

    private static final String ERROR_CUPO =
            "El cupo debe ser un número entero mayor que cero y menor o igual a cien.";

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

    private static String enDias(int dias) {
        return LocalDate.now().plusDays(dias).format(FORMATO);
    }

    @Test
    @UseCase(id = "UC-001")
    void muestraElFormularioDeAlta() {
        abrirElAlta();

        assertThat(pagina.getByLabel("Nombre")).isEmpty();
        assertThat(pagina.getByLabel("Fecha")).isEmpty();
        assertThat(pagina.getByLabel("Cupo")).isEmpty();
        assertThat(pagina.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Dar de alta"))).isEnabled();
    }

    @Test
    @UseCase(id = "UC-001", businessRules = "BR-003")
    void daDeAltaElTallerAbierto() {
        abrirElAlta();

        pagina.getByLabel("Nombre").fill("Taller de huerta");
        pagina.getByLabel("Fecha").fill(enDias(7));
        pagina.getByLabel("Cupo").fill("10");
        confirmarElAlta();

        assertThat(pagina.getByText(MENSAJE_ALTA)).isVisible();
        assertEquals(1, talleres.count());

        // El formulario vuelve vacío para dar de alta otro taller.
        assertThat(pagina.getByLabel("Nombre")).isEmpty();
        assertThat(pagina.getByLabel("Fecha")).isEmpty();
        assertThat(pagina.getByLabel("Cupo")).isEmpty();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-001")
    void rechazaElNombreFaltanteSinPerderLosDatos() {
        abrirElAlta();

        String fecha = enDias(7);
        pagina.getByLabel("Fecha").fill(fecha);
        pagina.getByLabel("Cupo").fill("10");
        confirmarElAlta();

        assertThat(pagina.getByText(ERROR_NOMBRE)).isVisible();
        assertThat(pagina.getByLabel("Fecha")).hasValue(fecha);
        assertThat(pagina.getByLabel("Cupo")).hasValue("10");
        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-001")
    void rechazaLaFechaConFormatoInvalidoSinPerderLosDatos() {
        abrirElAlta();

        pagina.getByLabel("Nombre").fill("Taller de huerta");
        pagina.getByLabel("Fecha").fill("32/13/2026");
        pagina.getByLabel("Cupo").fill("10");
        confirmarElAlta();

        assertThat(pagina.getByText(ERROR_FECHA_FORMATO)).isVisible();
        assertThat(pagina.getByLabel("Nombre")).hasValue("Taller de huerta");
        assertThat(pagina.getByLabel("Fecha")).hasValue("32/13/2026");
        assertThat(pagina.getByLabel("Cupo")).hasValue("10");
        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-001")
    void rechazaLaFechaNoPosteriorSinPerderLosDatos() {
        abrirElAlta();

        pagina.getByLabel("Nombre").fill("Taller de huerta");
        pagina.getByLabel("Fecha").fill(enDias(0));
        pagina.getByLabel("Cupo").fill("10");
        confirmarElAlta();

        assertThat(pagina.getByText(ERROR_FECHA_POSTERIOR)).isVisible();
        assertThat(pagina.getByLabel("Nombre")).hasValue("Taller de huerta");
        assertThat(pagina.getByLabel("Cupo")).hasValue("10");
        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = "BR-002")
    void rechazaElCupoFueraDeRangoSinPerderLosDatos() {
        abrirElAlta();

        String fecha = enDias(7);
        pagina.getByLabel("Nombre").fill("Taller de huerta");
        pagina.getByLabel("Fecha").fill(fecha);
        pagina.getByLabel("Cupo").fill("101");
        confirmarElAlta();

        assertThat(pagina.getByText(ERROR_CUPO)).isVisible();
        assertThat(pagina.getByLabel("Nombre")).hasValue("Taller de huerta");
        assertThat(pagina.getByLabel("Fecha")).hasValue(fecha);
        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A2: El bedel abandona el alta")
    void abandonarElAltaDescartaLosDatos() {
        abrirElAlta();

        pagina.getByLabel("Nombre").fill("Taller de huerta");
        pagina.getByLabel("Fecha").fill(enDias(7));
        pagina.getByLabel("Cupo").fill("10");

        pagina.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Inicio")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Inscripción a talleres"))).isVisible();

        pagina.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Dar de alta un taller")).click();
        assertThat(pagina.getByLabel("Nombre")).isEmpty();
        assertThat(pagina.getByLabel("Fecha")).isEmpty();
        assertThat(pagina.getByLabel("Cupo")).isEmpty();
        assertEquals(0, talleres.count());
    }
}
