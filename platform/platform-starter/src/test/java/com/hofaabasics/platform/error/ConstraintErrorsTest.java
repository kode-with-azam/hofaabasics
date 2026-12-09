package com.hofaabasics.platform.error;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

class ConstraintErrorsTest {

    private final ConstraintErrors errors = new ConstraintErrors(List.of(
            () -> Map.of("ux_price_live", "SKU_EXISTS", "ex_promotion_no_overlap", "PROMOTION_OVERLAPS"),
            () -> Map.of("ux_products_tenant_sku_live", "SKU_EXISTS")));

    private static DataIntegrityViolationException wrapped(String databaseMessage) {
        return new DataIntegrityViolationException("could not execute statement", new SQLException(databaseMessage));
    }

    @Test
    void postgresUniqueViolation() {
        var e = wrapped("ERROR: duplicate key value violates unique constraint \"ux_price_live\"\n  Detail: Key (tenant_id, sku)=(hofaa, SKU-1) already exists.");
        assertThat(errors.codeFor(e)).isEqualTo("SKU_EXISTS");
    }

    @Test
    void postgresExclusionViolation() {
        var e = wrapped("ERROR: conflicting key value violates exclusion constraint \"ex_promotion_no_overlap\"");
        assertThat(errors.codeFor(e)).isEqualTo("PROMOTION_OVERLAPS");
    }

    @Test
    void mongoDuplicateKey() {
        var e = wrapped("E11000 duplicate key error collection: storefront.products index: ux_products_tenant_sku_live dup key: { tenantId: \"hofaa\", sku: \"SKU-1\" }");
        assertThat(errors.codeFor(e)).isEqualTo("SKU_EXISTS");
    }

    @Test
    void anUnmappedConstraintFallsBack() {
        assertThat(errors.codeFor(wrapped("violates check constraint \"ck_something_new\""))).isEqualTo(ConstraintErrors.FALLBACK);
    }

    @Test
    void anErrorWithoutANameFallsBack() {
        assertThat(errors.codeFor(new DataIntegrityViolationException("no details"))).isEqualTo(ConstraintErrors.FALLBACK);
    }

    @Test
    void oneNameCannotMeanTwoCodes() {
        assertThatThrownBy(() -> new ConstraintErrors(List.of(
                () -> Map.of("ux_price_live", "SKU_EXISTS"),
                () -> Map.of("ux_price_live", "PRICE_EXISTS"))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ux_price_live");
    }
}