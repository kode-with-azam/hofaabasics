package com.hofaabasics.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.hofaabasics.platform.test.ErrorCatalog;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ErrorCatalogTest {
    @Test
    void everyErrorCodeIsDocumentedInTheContract() throws Exception {
        // Maven runs tests from the module folder (services/order-service), so the contract is two levels up
        var inCode = ErrorCatalog.codesInSource(Path.of("src/main/java"));
        var documented = ErrorCatalog.codesInDoc(Path.of("../../contracts/errors.md"));

        assertThat(documented).as("codes thrown in order-service but missing from contracts/errors.md")
                .containsAll(inCode);
    }
}