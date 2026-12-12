package edu.unam.talleres.arquitectura;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import jakarta.persistence.Entity;

@AnalyzeClasses(packages = "edu.unam.talleres", importOptions = ImportOption.DoNotIncludeTests.class)
class ReglasDeArquitecturaTest {

    @ArchTest
    static final ArchRule sinCiclosEntrePaquetes =
            slices().matching("edu.unam.talleres.(*)..").should().beFreeOfCycles();

    @ArchTest
    static final ArchRule controladorNoAccedeARepositorio =
            noClasses().that().resideInAPackage("..controlador..")
                    .should().dependOnClassesThat().resideInAPackage("..repositorio..");

    @ArchTest
    static final ArchRule controladorNoAccedeAEntidadesJpa =
            noClasses().that().resideInAPackage("..controlador..")
                    .should().dependOnClassesThat().areAnnotatedWith(Entity.class);

    @ArchTest
    static final ArchRule servicioNoAccedeAControlador =
            noClasses().that().resideInAPackage("..servicio..")
                    .should().dependOnClassesThat().resideInAPackage("..controlador..");

    @ArchTest
    static final ArchRule repositorioSoloAccedeAModelo =
            classes().that().resideInAPackage("..repositorio..")
                    .should().onlyDependOnClassesThat().resideInAnyPackage(
                            "..repositorio..",
                            "..modelo..",
                            "java..",
                            "org.springframework..",
                            "jakarta.persistence..");

    @ArchTest
    static final ArchRule modeloNoDependeDeOtrasCapas =
            classes().that().resideInAPackage("..modelo..")
                    .should().onlyDependOnClassesThat().resideInAnyPackage(
                            "..modelo..",
                            "java..",
                            "jakarta.persistence..");

    @ArchTest
    static final ArchRule dtoNoDependeDeOtrasCapas =
            classes().that().resideInAPackage("..dto..")
                    .should().onlyDependOnClassesThat().resideInAnyPackage(
                            "..dto..",
                            "java..");
}
