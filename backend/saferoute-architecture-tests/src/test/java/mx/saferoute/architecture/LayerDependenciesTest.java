package mx.saferoute.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Dirección de dependencias de la Clean Architecture (SDD §3.1, §4.3). */
class LayerDependenciesTest {

  private static JavaClasses classes;

  @BeforeAll
  static void importClasses() {
    classes =
        new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("mx.saferoute");
  }

  @Test
  void domain_frameworksDeInfraestructura_noSeUsan() {
    noClasses()
        .that()
        .resideInAPackage("mx.saferoute.domain..")
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage(
            "org.springframework..", "jakarta..", "org.hibernate..", "org.flywaydb..", "java.sql..")
        .check(classes);
  }

  @Test
  void domain_capasExteriores_noSeConocen() {
    noClasses()
        .that()
        .resideInAPackage("mx.saferoute.domain..")
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage(
            "mx.saferoute.application..",
            "mx.saferoute.infrastructure..",
            "mx.saferoute.api..",
            "mx.saferoute.worker..")
        .check(classes);
  }

  @Test
  void application_infraestructuraYPuntosDeEntrada_noSeConocen() {
    noClasses()
        .that()
        .resideInAPackage("mx.saferoute.application..")
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage(
            "mx.saferoute.infrastructure..", "mx.saferoute.api..", "mx.saferoute.worker..")
        .allowEmptyShould(true)
        .check(classes);
  }

  @Test
  void domain_paquetes_noFormanCiclos() {
    slices().matching("mx.saferoute.domain.(**)").should().beFreeOfCycles().check(classes);
  }
}
