package com.payment.backoffice;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

/** Spring Modulith: module boundaries of the backoffice (auth, access, configclients). */
class ModularityTests {

    static final ApplicationModules MODULES = ApplicationModules.of(BackofficeApiApplication.class);

    @Test
    @DisplayName("Module boundaries hold: no cycles, no internal access, only allowed dependencies")
    void verifiesModularStructure() {
        MODULES.verify();
    }

    @Test
    @DisplayName("Writes module documentation to target/spring-modulith-docs")
    void writesDocumentation() {
        new Documenter(MODULES).writeDocumentation();
    }
}
