package com.formai.api.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;

class ArchitectureTest {

    private static JavaClasses importedClasses;

    @BeforeAll
    static void setUp() {
        importedClasses = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.formai.api");
    }

    // Regla 1 — El dominio es puro (sin framework)
    @Test
    void domainShouldNotDependOnFrameworks() {
        noClasses().that().resideInAPackage("..domain..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("org.springframework..", "jakarta.persistence..", "org.hibernate..")
                .check(importedClasses);
    }

    // Regla 3 — El límite del Bounded Context: un BC solo entra a otro por su
    // interfaces.acl (fachada OHS) o su domain.model.events (evento de integración).
    // `shared` no es un BC — es infraestructura transversal (ver Regla 5): cualquier
    // BC puede depender de `shared`, así que esa dirección se ignora aquí también.
    @Test
    void modulesOnlyTalkThroughPublicFacadesOrEvents() {
        slices().matching("com.formai.api.(*)..")
                .namingSlices("BC $1")
                .should().notDependOnEachOther()
                .ignoreDependency(
                        resideInAPackage("com.formai.api.."),
                        resideInAnyPackage("..interfaces.acl..", "..domain.model.events.."))
                .ignoreDependency(
                        resideInAPackage("com.formai.api.."),
                        resideInAPackage("com.formai.api.shared.."))
                .check(importedClasses);
    }

    // Regla 4 — Sin ciclos entre Bounded Contexts
    @Test
    void boundedContextsAreFreeOfCycles() {
        slices().matching("com.formai.api.(*)..")
                .should().beFreeOfCycles()
                .check(importedClasses);
    }

    // Regla 5 — shared no depende de ningún Bounded Context
    @Test
    void sharedDoesNotDependOnAnyBoundedContext() {
        noClasses().that().resideInAPackage("com.formai.api.shared..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "com.formai.api.(*).domain..",
                        "com.formai.api.(*).application..",
                        "com.formai.api.(*).infrastructure..")
                .check(importedClasses);
    }

    // Naming — fachadas OHS viven en interfaces.acl.
    // allowEmptyShould(true): la regla no falla en un monolito que todavía no tiene fachadas.
    @Test
    void contextFacadesResideInInterfacesAcl() {
        classes().that().haveSimpleNameEndingWith("ContextFacade")
                .should().resideInAPackage("..interfaces.acl..")
                .allowEmptyShould(true)
                .check(importedClasses);
    }

    @Test
    void assignedLoadsStayInsidePlanningAndNeverLeakIntoTracking() {
        noClasses().that().resideInAPackage("com.formai.api.tracking..")
                .should().dependOnClassesThat().resideInAnyPackage("com.formai.api.planning.domain.model.valueobjects..",
                        "com.formai.api.planning.infrastructure..")
                .check(importedClasses);
        classes().that().haveSimpleName("AssignedLoad")
                .should().resideInAPackage("com.formai.api.planning.domain.model.valueobjects")
                .check(importedClasses);
    }

}
