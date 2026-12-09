package com.hofaabasics.storefront.pricing.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

// Storefront needs both databases to start: Postgres (pricing, users) and Mongo (catalog)
@SpringBootTest(properties = "STOREFRONT_DB_PASSWORD=not-used-in-tests")
@Testcontainers
class PriceSoftDeleteIT {

    @Container @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer(
            DockerImageName.parse("pgvector/pgvector:pg18").asCompatibleSubstituteFor("postgres"));

    @Container @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:8.0");

    @Autowired PriceJpaRepository prices;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void clean() { jdbc.update("DELETE FROM pricing.price"); }   // tests may hard-delete; the app can't

    private int rawRows() { return jdbc.queryForObject("SELECT count(*) FROM pricing.price", Integer.class); }

    @Test
    void deletedPriceIsHiddenButStillInTheTable() {
        var p = prices.save(PriceEntity.create("SKU-1", 1999));
        p.softDelete("admin-1");
        prices.save(p);

        assertThat(prices.findBySku("SKU-1")).isEmpty();          // the shop can't see it
        assertThat(rawRows()).isEqualTo(1);                       // but the row is kept
        assertThat(prices.findDeleted("hofaa"))
                .singleElement().extracting(PriceEntity::getDeletedBy).isEqualTo("admin-1");
    }

    @Test
    void restoreBringsItBack() {
        var p = prices.save(PriceEntity.create("SKU-1", 1999));
        p.softDelete("admin-1");
        prices.save(p);

        var id = prices.findDeleted("hofaa").getFirst().getId();

        assertThat(prices.restore(id, "hofaa", "admin-2")).isEqualTo(1);
        assertThat(prices.findBySku("SKU-1")).get().extracting(PriceEntity::getUpdatedBy).isEqualTo("admin-2");
        assertThat(prices.findDeleted("hofaa")).isEmpty();
    }

    @Test
    void aDeletedSkuCanBeCreatedAgain() {
        var old = prices.save(PriceEntity.create("SKU-1", 1999));
        old.softDelete("admin-1");
        prices.save(old);

        prices.save(PriceEntity.create("SKU-1", 2499));           // allowed: the unique index only covers live rows

        assertThat(prices.findBySku("SKU-1")).get().extracting(PriceEntity::getListCents).isEqualTo(2499L);
        assertThat(rawRows()).isEqualTo(2);
    }

    @Test
    void restoringIsRefusedWhileALiveCopyExists() {
        var old = prices.save(PriceEntity.create("SKU-1", 1999));
        old.softDelete("admin-1");
        prices.save(old);
        prices.save(PriceEntity.create("SKU-1", 2499));

        var id = prices.findDeleted("hofaa").getFirst().getId();

        assertThatThrownBy(() -> prices.restore(id, "hofaa", "admin-1"))   // two live SKU-1 rows would break ux_price_live
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}