package com.hofaabasics.storefront;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

class ModularityTest {
    static final ApplicationModules modules = ApplicationModules.of(StorefrontServiceApplication.class);

    @Test
    void boundariesHold() {
        modules.verify();   // no cycles, no use of another module's internals, only allowed dependencies
    }

    @Test
    void writeModuleDiagrams() {   // PlantUML files in target/spring-modulith-docs
        new Documenter(modules).writeModulesAsPlantUml().writeIndividualModulesAsPlantUml();
    }
}