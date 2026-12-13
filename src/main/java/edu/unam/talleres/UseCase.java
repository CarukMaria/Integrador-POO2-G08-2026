package edu.unam.talleres;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marca un método de prueba con el caso de uso, el escenario y las reglas de
 * negocio que verifica. Las pruebas viven en {@code src/test/java}; esta
 * anotación transversal vive en el paquete raíz (ADR-005).
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface UseCase {

    String id();

    String scenario() default "Main Success Scenario";

    String[] businessRules() default {};
}
