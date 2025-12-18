package com.example.customerportal.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

/**
 * Architecture tests using ArchUnit to enforce architectural rules.
 */
class ArchitectureTest {

    private static JavaClasses importedClasses;

    @BeforeAll
    static void setUp() {
        importedClasses = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.example.customerportal");
    }

    @Test
    void layeredArchitecture_shouldBeRespected() {
        layeredArchitecture()
            .consideringAllDependencies()
            .layer("Controller").definedBy("..controller..")
            .layer("Service").definedBy("..service..")
            .layer("Repository").definedBy("..repository..")
            .layer("Domain").definedBy("..domain..")
            .layer("DTO").definedBy("..dto..")
            .layer("Config").definedBy("..config..")
            .layer("Exception").definedBy("..exception..")
            .layer("Util").definedBy("..util..")

            .whereLayer("Controller").mayNotBeAccessedByAnyLayer()
            .whereLayer("Service").mayOnlyBeAccessedByLayers("Controller", "Config")
            .whereLayer("Repository").mayOnlyBeAccessedByLayers("Service", "Util", "Config")
            .whereLayer("Domain").mayOnlyBeAccessedByLayers(
                "Controller", "Service", "Repository", "DTO", "Config", "Exception", "Util")

            .check(importedClasses);
    }

    @Test
    void controllers_shouldNotAccessRepositoriesDirectly() {
        noClasses()
            .that().resideInAPackage("..controller..")
            .should().dependOnClassesThat().resideInAPackage("..repository..")
            .because("Controllers should use Services, not Repositories directly")
            .check(importedClasses);
    }

    @Test
    void services_shouldNotDependOnControllers() {
        noClasses()
            .that().resideInAPackage("..service..")
            .should().dependOnClassesThat().resideInAPackage("..controller..")
            .because("Services should not depend on Controllers")
            .check(importedClasses);
    }

    @Test
    void repositories_shouldOnlyAccessDomainClasses() {
        classes()
            .that().resideInAPackage("..repository..")
            .should().onlyDependOnClassesThat()
            .resideInAnyPackage(
                "..repository..",
                "..domain..",
                "java..",
                "org.springframework..",
                "jakarta.."
            )
            .because("Repositories should only work with domain entities")
            .check(importedClasses);
    }

    @Test
    void controllers_shouldBeNamedCorrectly() {
        classes()
            .that().resideInAPackage("..controller..")
            .should().haveSimpleNameEndingWith("Controller")
            .because("Controller classes should have 'Controller' suffix")
            .check(importedClasses);
    }

    @Test
    void services_shouldBeNamedCorrectly() {
        classes()
            .that().resideInAPackage("..service..")
            .and().areNotInterfaces()
            .should().haveSimpleNameEndingWith("Service")
            .orShould().haveSimpleNameEndingWith("Handler")
            .because("Service classes should have 'Service' or 'Handler' suffix")
            .check(importedClasses);
    }

    @Test
    void repositories_shouldBeNamedCorrectly() {
        classes()
            .that().resideInAPackage("..repository..")
            .should().haveSimpleNameEndingWith("Repository")
            .because("Repository classes should have 'Repository' suffix")
            .check(importedClasses);
    }

    @Test
    void dtos_shouldNotDependOnRepositories() {
        noClasses()
            .that().resideInAPackage("..dto..")
            .should().dependOnClassesThat().resideInAPackage("..repository..")
            .because("DTOs should not depend on Repositories")
            .check(importedClasses);
    }

    @Test
    void dtos_shouldNotDependOnServices() {
        noClasses()
            .that().resideInAPackage("..dto..")
            .should().dependOnClassesThat().resideInAPackage("..service..")
            .because("DTOs should not depend on Services")
            .check(importedClasses);
    }

    @Test
    void domainEntities_shouldNotDependOnSpringComponents() {
        noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                "..controller..",
                "..service..",
                "..repository..",
                "..dto..",
                "..config.."
            )
            .because("Domain entities should be independent of framework-specific layers")
            .check(importedClasses);
    }
}
