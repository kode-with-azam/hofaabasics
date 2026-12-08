package com.hofaabasics.order;

import com.hofaabasics.platform.test.HexagonalRules;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "com.hofaabasics.order", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {
    @ArchTest static final ArchRule domainIsPure = HexagonalRules.DOMAIN_IS_PURE;
    @ArchTest static final ArchRule layers = HexagonalRules.LAYERS;
    @ArchTest static final ArchRule auditedOnlyInApplication = HexagonalRules.AUDITED_ONLY_IN_APPLICATION;
    @ArchTest static final ArchRule noOwnControllerAdvice = HexagonalRules.NO_OWN_CONTROLLER_ADVICE;
}