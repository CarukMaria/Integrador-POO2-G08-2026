package edu.unam.talleres;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import edu.unam.talleres.modelo.EstadoInscripcion;
import edu.unam.talleres.modelo.Inscripcion;
import edu.unam.talleres.modelo.InscripcionException;
import edu.unam.talleres.modelo.Taller;
import edu.unam.talleres.repositorio.InscripcionRepository;
import edu.unam.talleres.repositorio.TallerRepository;
import edu.unam.talleres.servicio.CancelacionService;
import edu.unam.talleres.servicio.InscripcionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

@SpringBootTest
@Import(ConcurrenciaOptimistaIT.SincronizadorConfig.class)
class ConcurrenciaOptimistaIT {

    private static final Instant INSTANTE = Instant.parse("2026-12-16T15:00:00Z");

    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");

    private static final LocalDate HOY = LocalDate.of(2026, 12, 16);

    @Autowired
    private InscripcionService inscripciones;

    @Autowired
    private CancelacionService cancelaciones;

    @Autowired
    private InscripcionRepository repositorioInscripciones;

    @Autowired
    private TallerRepository talleres;

    @Autowired
    private AtomicReference<CyclicBarrier> barreraLectura;

    @BeforeEach
    void limpiarBase() {
        barreraLectura.set(null);
        repositorioInscripciones.deleteAll();
        talleres.deleteAll();
    }

    @AfterEach
    void limpiarBarrera() {
        barreraLectura.set(null);
    }

    @Test
    void traduceElConflictoRealDeDosInscripcionesSimultaneas() throws Exception {
        Taller taller = talleres.save(new Taller("Taller de huerta", HOY.plusDays(7), HOY.plusDays(5), HOY, 2));
        barreraLectura.set(new CyclicBarrier(2));

        List<ResultadoOperacion> resultados = ejecutarEnParalelo(
                () -> inscripciones.inscribir(taller.getId(), "Ana Perez", "11111111"),
                () -> inscripciones.inscribir(taller.getId(), "Beto Gomez", "22222222"));

        assertEquals(1, resultados.stream().filter(ResultadoOperacion::completada).count(), resultados.toString());
        RuntimeException conflicto = resultados.stream()
                .map(ResultadoOperacion::error)
                .filter(error -> error != null)
                .findFirst()
                .orElseThrow();
        assertInstanceOf(InscripcionException.class, conflicto);
        assertEquals("El taller cambió y la inscripción no quedó hecha.", conflicto.getMessage());
        assertInstanceOf(ObjectOptimisticLockingFailureException.class, conflicto.getCause());
        assertEquals(1, repositorioInscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE));
    }

    @Test
    void traduceElConflictoRealDeDosCancelacionesSimultaneas() throws Exception {
        Taller taller = talleres.save(new Taller("Taller de huerta", HOY.plusDays(7), HOY.plusDays(5), HOY, 2));
        inscripciones.inscribir(taller.getId(), "Ana Perez", "11111111");
        Inscripcion vigente = repositorioInscripciones
                .findByTallerAndEstadoOrderByIdAsc(taller, EstadoInscripcion.VIGENTE)
                .getFirst();
        barreraLectura.set(new CyclicBarrier(2));

        List<ResultadoOperacion> resultados = ejecutarEnParalelo(
                () -> cancelaciones.cancelar(vigente.getId()),
                () -> cancelaciones.cancelar(vigente.getId()));

        assertEquals(1, resultados.stream().filter(ResultadoOperacion::completada).count(), resultados.toString());
        RuntimeException conflicto = resultados.stream()
                .map(ResultadoOperacion::error)
                .filter(error -> error != null)
                .findFirst()
                .orElseThrow();
        assertInstanceOf(InscripcionException.class, conflicto);
        assertEquals("La inscripción ya no está vigente.", conflicto.getMessage());
        assertInstanceOf(ObjectOptimisticLockingFailureException.class, conflicto.getCause());
        assertEquals(0, repositorioInscripciones.countByTallerAndEstado(taller, EstadoInscripcion.VIGENTE));
    }

    private List<ResultadoOperacion> ejecutarEnParalelo(Runnable primera, Runnable segunda) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<ResultadoOperacion> futuroUno = executor.submit(() -> ejecutar(primera));
            Future<ResultadoOperacion> futuroDos = executor.submit(() -> ejecutar(segunda));
            return List.of(futuroUno.get(20, TimeUnit.SECONDS), futuroDos.get(20, TimeUnit.SECONDS));
        } finally {
            executor.shutdownNow();
            executor.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    private ResultadoOperacion ejecutar(Runnable operacion) {
        try {
            operacion.run();
            return new ResultadoOperacion(true, null);
        } catch (RuntimeException ex) {
            return new ResultadoOperacion(false, ex);
        }
    }

    private record ResultadoOperacion(boolean completada, RuntimeException error) {
    }

    @TestConfiguration
    static class SincronizadorConfig {

        @Bean
        @Primary
        Clock relojFijo() {
            return Clock.fixed(INSTANTE, ZONA);
        }

        @Bean
        AtomicReference<CyclicBarrier> barreraLectura() {
            return new AtomicReference<>();
        }

        @Bean
        BeanPostProcessor sincronizadorTallerRepository(AtomicReference<CyclicBarrier> barreraLectura) {
            return new BeanPostProcessor() {
                @Override
                public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
                    if (!(bean instanceof TallerRepository)) {
                        return bean;
                    }
                    return Proxy.newProxyInstance(
                            TallerRepository.class.getClassLoader(),
                            new Class<?>[] { TallerRepository.class },
                            (proxy, method, args) -> {
                                try {
                                    Object resultado = method.invoke(bean, args);
                                    if ("buscarParaInscribir".equals(method.getName())) {
                                        CyclicBarrier barrera = barreraLectura.get();
                                        if (barrera != null) {
                                            barrera.await(10, TimeUnit.SECONDS);
                                        }
                                    }
                                    return resultado;
                                } catch (InvocationTargetException ex) {
                                    throw ex.getTargetException();
                                }
                            });
                }
            };
        }
    }
}
