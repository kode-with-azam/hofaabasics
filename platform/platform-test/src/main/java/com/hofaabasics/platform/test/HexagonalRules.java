package com.hofaabasics.platform.test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.lang.ArchRule;

/** The hexagonal rules every service checks (Step 1.4). */
public final class HexagonalRules {

    /** The domain is plain Java: no framework, persistence, JSON or messaging types. */
    public static final ArchRule DOMAIN_IS_PURE = noClasses().that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework..", "jakarta.persistence..", "tools.jackson..",
                    "com.fasterxml..", "org.apache.kafka..")
            .allowEmptyShould(true);   // a service with no domain classes yet passes

    /** Adapters call the application, the application calls the domain; never the other way. */
    public static final ArchRule LAYERS = layeredArchitecture().consideringOnlyDependenciesInLayers()
            .withOptionalLayers(true)  // a service may not have every layer yet
            .layer("domain").definedBy("..domain..")
            .layer("application").definedBy("..application..")
            .layer("adapter").definedBy("..adapter..")
            .whereLayer("adapter").mayNotBeAccessedByAnyLayer()
            .whereLayer("application").mayOnlyBeAccessedByLayers("adapter")
            .whereLayer("domain").mayOnlyBeAccessedByLayers("application", "adapter");

    /** Aspect annotations belong on application services only (Step 1.7). */
    public static final ArchRule AUDITED_ONLY_IN_APPLICATION =
    com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods()
            .that().areAnnotatedWith("com.hofaabasics.platform.aop.AuditedAction")
            .should().beDeclaredInClassesThat().resideInAPackage("..application..")
            .allowEmptyShould(true);
    
    /** Only the platform may define a @RestControllerAdvice (Step 1.9). */
    public static final ArchRule NO_OWN_CONTROLLER_ADVICE = noClasses()
        .that().resideOutsideOfPackage("com.hofaabasics.platform..")
        .should().beAnnotatedWith("org.springframework.web.bind.annotation.RestControllerAdvice")
        .allowEmptyShould(true);

    private HexagonalRules() {}
}