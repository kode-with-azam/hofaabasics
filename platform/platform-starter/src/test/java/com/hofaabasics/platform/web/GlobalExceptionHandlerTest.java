package com.hofaabasics.platform.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.hofaabasics.platform.aop.FeatureNotInPlan;
import com.hofaabasics.platform.error.ConstraintErrors;
import com.hofaabasics.platform.error.DomainException;
import com.hofaabasics.platform.error.ErrorKind;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;

class GlobalExceptionHandlerTest {
   
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler(
                new ConstraintErrors(List.of(() -> Map.of("ux_price_live", "SKU_EXISTS"))));

    static class OutOfStock extends DomainException {   // what a service's domain will define
        OutOfStock(String sku, int available) {
            super("OUT_OF_STOCK", ErrorKind.CONFLICT, "Only " + available + " left for " + sku,
                    Map.of("sku", sku, "available", available));
        }
    }

    static class PricingDown extends DomainException {   // what an adapter throws when its dependency is down
        PricingDown() {
            super("DEPENDENCY_UNAVAILABLE", ErrorKind.UNAVAILABLE, "Prices are not available right now", Map.of());
        }
    }

    @AfterEach void clearMdc() { MDC.clear(); }

    @Test void aDomainExceptionUsesItsKindCodeAndDetails() {
        ProblemDetail pd = handler.domain(new OutOfStock("LAP-001", 2)).getBody();
        assertThat(pd.getStatus()).isEqualTo(409);
        assertThat(pd.getProperties()).containsEntry("code", "OUT_OF_STOCK").containsEntry("sku", "LAP-001");
        assertThat(pd.getDetail()).isEqualTo("Only 2 left for LAP-001");
    }

    @Test void aBadCursorIs400() {
        ProblemDetail pd = handler.invalidCursor(new InvalidCursor());
        assertThat(pd.getStatus()).isEqualTo(400);
        assertThat(pd.getProperties()).containsEntry("code", "INVALID_CURSOR");
    }

    @Test void aFeatureOutsideThePlanIs403() {
        ProblemDetail pd = handler.featureNotInPlan(new FeatureNotInPlan("report-pdf"));
        assertThat(pd.getStatus()).isEqualTo(403);
        assertThat(pd.getProperties()).containsEntry("code", "FEATURE_NOT_IN_PLAN");
    }

    @Test void anUnexpectedErrorLeaksNothing() {
        ProblemDetail pd = handler.unexpected(new IllegalStateException("SELECT * FROM orders.secret failed at Foo.java:42"));
        assertThat(pd.getStatus()).isEqualTo(500);
        assertThat(pd.getProperties()).containsEntry("code", "INTERNAL_ERROR");
        assertThat(pd.toString()).doesNotContain("SELECT", "Foo.java", "IllegalStateException");
    }

    @Test void theCorrelationIdIsIncludedWhenKnown() {
        MDC.put("correlationId", "c-123");
        assertThat(handler.invalidCursor(new InvalidCursor()).getProperties()).containsEntry("correlationId", "c-123");
    }

    @Test void everyKindHasAStatus() {
        for (ErrorKind kind : ErrorKind.values()) {
            assertThat(GlobalExceptionHandler.statusOf(kind)).isNotNull();
        }
    }

    @Test
    void aNamedConstraintBecomesItsCode() {
        var e = new DataIntegrityViolationException("could not execute statement", new java.sql.SQLException(
                "ERROR: duplicate key value violates unique constraint \"ux_price_live\""));

        ProblemDetail pd = handler.integrity(e);

        assertThat(pd.getStatus()).isEqualTo(409);
        assertThat(pd.getProperties()).containsEntry("code", "SKU_EXISTS");
        assertThat(pd.toString()).doesNotContain("ux_price_live");   // internal names never leave the service
    }

    @Test
    void anUnmappedConstraintFallsBackToDataConflict() {
        var e = new DataIntegrityViolationException("could not execute statement", new java.sql.SQLException(
                "ERROR: new row violates check constraint \"ck_something_new\""));

        assertThat(handler.integrity(e).getProperties()).containsEntry("code", "DATA_CONFLICT");
    }
    
    @Test
    void anUnavailableDependencyTellsTheClientWhenToRetry() {
        var response = handler.domain(new PricingDown());
        assertThat(response.getStatusCode().value()).isEqualTo(503);
        assertThat(response.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo("5");
        assertThat(response.getBody().getProperties()).containsEntry("code", "DEPENDENCY_UNAVAILABLE");
    }

    @Test
    void otherDomainErrorsHaveNoRetryAfter() {
        assertThat(handler.domain(new OutOfStock("LAP-001", 2)).getHeaders().containsHeader(HttpHeaders.RETRY_AFTER)).isFalse();
    }

    @Test
    void springsBuiltInErrorsGetOurCodeAndCorrelationId() throws Exception {
        MDC.put("correlationId", "test-corr-1");
        try {
            // Goes through Spring's real path, where the body starts out null (a 405 takes the same path as a 404)
            ResponseEntity<Object> response = handler.handleException(
                    new HttpRequestMethodNotSupportedException("DELETE"),
                    new ServletWebRequest(new MockHttpServletRequest()));

            assertThat(response.getStatusCode().value()).isEqualTo(405);
            var pd = (ProblemDetail) response.getBody();
            assertThat(pd.getProperties())
                    .containsEntry("code", "METHOD_NOT_ALLOWED")
                    .containsEntry("correlationId", "test-corr-1");
        } finally {
            MDC.remove("correlationId");
        }
    }
}