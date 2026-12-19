package com.hofaabasics.storefront;

import static org.assertj.core.api.Assertions.assertThat;

import com.hofaabasics.storefront.pricing.domain.port.in.SetListPrice;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@SpringBootTest(properties = {"STOREFRONT_DB_PASSWORD=not-used-in-tests"})       // keep the rows in the outbox to look at
@Import(TestcontainersConfiguration.class)
class PriceAuditIT {

    @Autowired SetListPrice setListPrice;
    @Autowired JdbcClient jdbc;

    @AfterEach
    void clearUser() { SecurityContextHolder.clearContext(); }

    @Test
    void aStaffPriceChangeWritesAnAuditRowInTheSameTransaction() {
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("staff-sub-1", null, "ROLE_staff"));     // getName() = the token's subject
        String sku = "AUD-" + UUID.randomUUID().toString().substring(0, 8);

        setListPrice.set(sku, 119900);

        Map<String, Object> row = jdbc.sql("""
                SELECT topic, aggregate_id, event_type,
                       payload->'payload'->>'action'     AS action,
                       payload->'payload'->>'resourceId' AS resource,
                       payload->'payload'->>'actorId'    AS actor,
                       payload->'payload'->>'actorType'  AS actor_type,
                       payload->'payload'->>'sourceService' AS source
                FROM pricing.outbox WHERE payload->'payload'->>'resourceId' = :sku
                """).param("sku", sku).query().singleRow();
        assertThat(row).containsEntry("topic", "audit.events")
                .containsEntry("aggregate_id", "hofaa")                        // key = tenant
                .containsEntry("event_type", "AuditRecorded")
                .containsEntry("action", "PRICE_CHANGED")
                .containsEntry("actor", "staff-sub-1")
                .containsEntry("actor_type", "STAFF")
                .containsEntry("source", "storefront-service");
    }

    @Test
    void aRefusedPriceChangeLeavesNoAuditRow() {
        String sku = "AUD-" + UUID.randomUUID().toString().substring(0, 8);
        try {
            setListPrice.set(sku, 0);                                          // rejected: listCents must be positive
        } catch (IllegalArgumentException expected) {
        }
        assertThat(jdbc.sql("SELECT count(*) FROM pricing.outbox WHERE payload->'payload'->>'resourceId' = :sku")
                .param("sku", sku).query(Long.class).single()).isZero();
    }
}