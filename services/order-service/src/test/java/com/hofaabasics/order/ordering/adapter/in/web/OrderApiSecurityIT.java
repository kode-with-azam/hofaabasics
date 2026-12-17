package com.hofaabasics.order.ordering.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hofaabasics.order.ordering.domain.DomainEvent;
import com.hofaabasics.order.ordering.domain.OrderId;
import com.hofaabasics.order.ordering.domain.port.out.EventPublisher;
import com.hofaabasics.order.ordering.domain.port.out.OrderRepository;
import com.hofaabasics.order.ordering.domain.port.out.PriceLookup;
import com.hofaabasics.platform.money.Money;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/** The real security chain from the platform starter, real controllers, real database; only Keycloak is faked. */
@SpringBootTest(properties = "ORDERS_DB_PASSWORD=not-used-in-tests")
@AutoConfigureMockMvc
@Testcontainers
class OrderApiSecurityIT {

    @Container @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer(
            DockerImageName.parse("pgvector/pgvector:pg18").asCompatibleSubstituteFor("postgres"));

    /** Stand-ins for the two placeholders: a fixed price list, and a publisher that does nothing. */
    @TestConfiguration
    static class Fakes {
        @Bean @Primary
        PriceLookup fixedPrices() {
            return skus -> skus.stream().collect(Collectors.toMap(Function.identity(), sku -> Money.ofCents(1500)));
        }
        @Bean @Primary
        EventPublisher ignoreEvents() {
            return (DomainEvent event) -> { };
        }
    }

    @Autowired MockMvc mvc;
    @Autowired OrderRepository orders;

    /** A token as Keycloak would issue it for a shopper; the signature check is skipped, the rules are not. */
    private static RequestPostProcessor customer(String subject) {
        return jwt().jwt(token -> token.subject(subject)).authorities(new SimpleGrantedAuthority("ROLE_customer"));
    }

    @Test
    void listingWithoutATokenIs401() throws Exception {
        mvc.perform(get("/api/orders")).andExpect(status().isUnauthorized());
    }

    @Test
    void aCustomerCanListTheirOrders() throws Exception {
        mvc.perform(get("/api/orders").with(customer("alice-" + UUID.randomUUID())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray());
    }

    @Test
    void aCustomerCannotUseTheAdminApi() throws Exception {
        mvc.perform(post("/api/admin/products").with(customer("alice")))
                .andExpect(status().isForbidden());              // refused by the security chain, before any controller
    }

    @Test
    void placingWithoutATokenIs401() throws Exception {
        mvc.perform(post("/api/orders").header("Idempotency-Key", UUID.randomUUID().toString()).contentType(MediaType.APPLICATION_JSON).content("{\"lines\":[]}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void aCustomerIdInTheBodyIsIgnored() throws Exception {
        String alice = "alice-" + UUID.randomUUID();
        var result = mvc.perform(post("/api/orders").header("Idempotency-Key", UUID.randomUUID().toString()).with(customer(alice))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "customerId": "bob", "lines": [ { "sku": "SKU-1", "quantity": 2 } ] }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        String location = result.getResponse().getHeader("Location");           // /api/orders/<uuid>
        var id = new OrderId(UUID.fromString(location.substring(location.lastIndexOf('/') + 1)));
        var saved = orders.findById(id).orElseThrow();

        assertThat(saved.customerId().value()).isEqualTo(alice);               // the token's sub, not "bob"
        assertThat(saved.total()).isEqualTo(Money.ofCents(3000));               // 2 x the price from the price service, not from the client
    }

    @Test
    void anOrderWithoutLinesIs400() throws Exception {
        mvc.perform(post("/api/orders").header("Idempotency-Key", UUID.randomUUID().toString()).with(customer("alice"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"lines\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void placingWithoutAnIdempotencyKeyIs400() throws Exception {
        mvc.perform(post("/api/orders").with(customer("alice-" + UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lines\":[{\"sku\":\"SKU-1\",\"quantity\":1}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").exists());          // the platform's ProblemDetail, whatever code it maps to
    }

    @Test
    void aMalformedIdempotencyKeyIs400() throws Exception {
        mvc.perform(post("/api/orders").header("Idempotency-Key", "x").with(customer("alice-" + UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lines\":[{\"sku\":\"SKU-1\",\"quantity\":1}]}"))
                .andExpect(status().isBadRequest());               // fails @Pattern: 8 to 64 letters, digits, dashes
    }
}