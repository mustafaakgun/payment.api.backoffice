package com.payment.backoffice;

import com.payment.common.config.RefreshableProperties;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.springframework.boot.context.properties.ConfigurationProperties;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.simpleNameEndingWith;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * The hexagon inside every module of the backoffice (hexagonal-architecture skill). What an endpoint requires is data
 * ({@code security.api_authorities}), checked by {@code EndpointRegistryTest}.
 */
@AnalyzeClasses(packages = "com.payment.backoffice", importOptions = ImportOption.DoNotIncludeTests.class)
class HexagonalArchitectureTest {

    @ArchTest
    static final ArchRule domainIsPlainJava = noClasses().that().resideInAPackage("..backoffice..domain..")
            .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta..",
                    "org.apache.kafka..", "tools.jackson..", "..application..", "..adapter..");

    @ArchTest
    static final ArchRule applicationKnowsNoTechnology = noClasses().that()
            .resideInAPackage("..backoffice..application..")
            .should().dependOnClassesThat().resideInAnyPackage("..adapter..", "jakarta.persistence..",
                    "org.springframework.cloud..", "org.springframework.security..", "org.springframework.web.client..",
                    "org.apache.kafka..");

    @ArchTest
    static final ArchRule inboundAdaptersUseOnlyInputPorts = noClasses().that()
            .resideInAPackage("..backoffice..adapter.in..")
            .should().dependOnClassesThat().resideInAnyPackage("..adapter.out..", "..application.port.out..")
            .orShould().dependOnClassesThat(resideInAPackage("com.payment.backoffice..")
                    .and(simpleNameEndingWith("Service")));

    @ArchTest
    static final ArchRule outboundAdaptersDoNotUseInbound = noClasses().that()
            .resideInAPackage("..backoffice..adapter.out..")
            .should().dependOnClassesThat().resideInAPackage("..adapter.in..");

    /** Settings are records ({@code @ConfigurationProperties}: restart; {@code @RefreshableProperties}: at once). */
    @ArchTest
    static final ArchRule configurationPropertiesAreRecords = classes()
            .that().areAnnotatedWith(ConfigurationProperties.class)
            .or().areAnnotatedWith(RefreshableProperties.class)
            .should().beRecords()
            .allowEmptyShould(true);
}
