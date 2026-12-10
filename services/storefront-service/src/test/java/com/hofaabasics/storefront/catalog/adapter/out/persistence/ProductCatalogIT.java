package com.hofaabasics.storefront.catalog.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.hofaabasics.storefront.catalog.ProductQueries;
import com.hofaabasics.storefront.catalog.adapter.out.persistence.ProductDocument;
import com.hofaabasics.storefront.catalog.adapter.out.persistence.ProductMongoRepository;
import com.hofaabasics.storefront.catalog.domain.Product;
import com.hofaabasics.storefront.catalog.domain.port.ProductCatalog;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DuplicateKeyException;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

// storefront-service also needs its Postgres (pricing, users) to start; each container is the service's own store.
@SpringBootTest(properties = "STOREFRONT_DB_PASSWORD=not-used-in-tests")
@Testcontainers
class ProductCatalogIT {

    @org.junit.jupiter.api.BeforeEach void emptyTheCollection() { repo.deleteAll(); }

    @Container @ServiceConnection static MongoDBContainer mongo = new MongoDBContainer("mongo:8.0");
    @Container @ServiceConnection static PostgreSQLContainer pg = new PostgreSQLContainer("postgres:18");

    @Autowired ProductCatalog catalog;     // the port
    @Autowired ProductQueries queries;     // the module's public API
    @Autowired ProductMongoRepository repo;

    private Product laptop(String name) {
        return new Product("LAP-001", name, "laptops", "14-inch, 16 GB",
                Map.of("ramGb", "16", "cpu", "Ryzen 7"), true);
    }

    @Test void savesAndFindsAProductThroughThePublicApi() {
        catalog.save(laptop("ThinkPad T14"));

        assertThat(queries.bySku("LAP-001")).get()
                .satisfies(v -> assertThat(v.name()).isEqualTo("ThinkPad T14"));
        assertThat(catalog.findBySku("LAP-001")).get()
                .satisfies(p -> assertThat(p.attributes()).containsEntry("cpu", "Ryzen 7"));
    }

    @Test void savingAgainUpdatesTheSameDocument() {
        catalog.save(laptop("ThinkPad T14"));
        catalog.save(laptop("ThinkPad T14 Gen 5"));

        assertThat(repo.count()).isEqualTo(1);
        assertThat(catalog.findBySku("LAP-001")).get()
                .satisfies(p -> assertThat(p.name()).isEqualTo("ThinkPad T14 Gen 5"));
    }

    @Test void standardFieldsAreFilledAutomatically() {
        catalog.save(laptop("ThinkPad T14"));

        ProductDocument doc = repo.findByTenantIdAndSku("hofaa", "LAP-001").orElseThrow();
        assertThat(doc.getCreatedBy()).isEqualTo("system:storefront-service");
        assertThat(doc.getCreatedAt()).isNotNull();
        assertThat(doc.getVersion()).isNotNull();
    }

    @Test void theSameSkuTwiceInOneShopIsRefusedByTheIndex() {
        catalog.save(laptop("ThinkPad T14"));
        var duplicate = repo.findByTenantIdAndSku("hofaa", "LAP-001").orElseThrow();
        duplicate.setId(null);                 // pretend it is a brand-new document with the same SKU
        duplicate.setVersion(null);

        assertThatThrownBy(() -> repo.save(duplicate)).isInstanceOf(DuplicateKeyException.class);
    }
}