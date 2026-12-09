package com.hofaabasics.storefront;

import static org.assertj.core.api.Assertions.assertThat;

import com.hofaabasics.platform.test.ErrorCatalog;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ErrorCatalogTest {
    @Test
    void everyErrorCodeIsDocumentedInTheContract() throws Exception {
        assertThat(ErrorCatalog.codesInDoc(Path.of("../../contracts/errors.md")))
                .as("codes returned by storefront-service but missing from contracts/errors.md")
                .containsAll(ErrorCatalog.codesInSource(Path.of("src/main/java")));
    }
}