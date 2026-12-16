package com.hofaabasics.storefront.pricing.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.time.Instant;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import com.hofaabasics.platform.error.ConstraintErrors;
import com.hofaabasics.platform.money.Money;

@SpringBootTest(properties = "STOREFRONT_DB_PASSWORD=not-used-in-tests")
@Testcontainers
class PromotionIT {

    @Container @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer(
            DockerImageName.parse("pgvector/pgvector:pg18").asCompatibleSubstituteFor("postgres"));

    @Container @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:8.0");

    static final Instant JAN_1  = Instant.parse("2027-01-01T05:00:00Z");   // midnight in Toronto
    static final Instant JAN_8  = Instant.parse("2027-01-08T05:00:00Z");
    static final Instant JAN_15 = Instant.parse("2027-01-15T05:00:00Z");

    @Autowired PromotionJpaRepository promotions;
    @Autowired JdbcTemplate jdbc;
    @Autowired ConstraintErrors constraintErrors;   // import com.hofaabasics.platform.error.ConstraintErrors
    @Autowired JpaPriceBook book;
    @Autowired PriceJpaRepository prices;
    
    @BeforeEach
    void clean() { jdbc.update("DELETE FROM pricing.promotion"); }

    @Test
    void findsThePromotionActiveAtAMoment() {
        promotions.save(PromotionEntity.plan("SKU-1", 1499, JAN_1, JAN_8));

        assertThat(promotions.findActive("SKU-1", JAN_1)).isPresent();                       // start is included
        assertThat(promotions.findActive("SKU-1", Instant.parse("2027-01-04T17:00:00Z"))).isPresent();
        assertThat(promotions.findActive("SKU-1", JAN_8)).isEmpty();                         // end is excluded
        assertThat(promotions.findActive("SKU-1", Instant.parse("2026-12-31T12:00:00Z"))).isEmpty();
    }

    @Test
    void anOverlappingPromotionIsRefusedByTheDatabase() {
        promotions.save(PromotionEntity.plan("SKU-1", 1499, JAN_1, JAN_8));

        // 4 Jan to 15 Jan overlaps 4-8 Jan of the first one
        var overlapping = PromotionEntity.plan("SKU-1", 1299, Instant.parse("2027-01-04T05:00:00Z"), JAN_15);

        assertThatThrownBy(() -> promotions.save(overlapping))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ex_promotion_no_overlap");
    }

    @Test
    void backToBackPromotionsAreAllowed() {
        promotions.save(PromotionEntity.plan("SKU-1", 1499, JAN_1, JAN_8));
        promotions.save(PromotionEntity.plan("SKU-1", 1299, JAN_8, JAN_15));   // starts exactly when the first ends

        assertThat(promotions.findActive("SKU-1", JAN_8)).get()
                .extracting(PromotionEntity::getSaleCents).isEqualTo(1299L);
    }

    @Test
    void otherSkusDoNotConflict() {
        promotions.save(PromotionEntity.plan("SKU-1", 1499, JAN_1, JAN_8));
        promotions.save(PromotionEntity.plan("SKU-2", 999, JAN_1, JAN_8));      // same dates, different SKU

        assertThat(promotions.findActive("SKU-2", JAN_1)).isPresent();
    }

    @Test
    void aPeriodThatEndsBeforeItStartsIsRefused() {
        assertThatThrownBy(() -> promotions.save(PromotionEntity.plan("SKU-1", 1499, JAN_8, JAN_1)))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_promotion_period");
    }

    @Test
    void aDeletedPromotionDoesNotBlockANewOne() {
        var old = promotions.save(PromotionEntity.plan("SKU-1", 1499, JAN_1, JAN_8));
        old.softDelete("admin-1");
        promotions.save(old);

        promotions.save(PromotionEntity.plan("SKU-1", 1299, JAN_1, JAN_8));     // same period, allowed now

        assertThat(promotions.findActive("SKU-1", JAN_1)).get()
                .extracting(PromotionEntity::getSaleCents).isEqualTo(1299L);
    }

    @Test
    void theRealOverlapErrorMapsToItsCode() {
        promotions.save(PromotionEntity.plan("SKU-1", 1499, JAN_1, JAN_8));

        var error = catchThrowable(() -> promotions.save(PromotionEntity.plan("SKU-1", 1299, JAN_1, JAN_15)));

        assertThat(constraintErrors.codeFor(error)).isEqualTo("PROMOTION_OVERLAPS");
    }

    @Test
    void anActivePromotionBeatsTheListPrice() {
        var now = Instant.now();
        prices.save(PriceEntity.create("PROMO-001", 10000));
        prices.save(PriceEntity.create("PROMO-002", 20000));
        promotions.save(PromotionEntity.plan("PROMO-001", 7500, now.minusSeconds(60), now.plusSeconds(3600)));

        var current = book.currentPrices(Set.of("PROMO-001", "PROMO-002"), now);

        assertThat(current).containsEntry("PROMO-001", Money.ofCents(7500))     // promotion
                           .containsEntry("PROMO-002", Money.ofCents(20000));   // list price
    }
}