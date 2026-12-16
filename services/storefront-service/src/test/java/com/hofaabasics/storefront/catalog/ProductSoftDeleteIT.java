package com.hofaabasics.storefront.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.hofaabasics.storefront.catalog.domain.ProductNotFound;
import com.hofaabasics.storefront.catalog.domain.port.ProductCatalog;
import com.hofaabasics.storefront.catalog.domain.port.in.GetProduct;
import com.hofaabasics.storefront.catalog.domain.port.in.UpdateProduct;
import java.util.Map;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest
@DirtiesContext                                   // the last test stops Redis: never reuse this context
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
// + the class annotations and container fields from ProductSoftDeleteIT (Mongo, Postgres)
class CatalogCacheIT {

    @Container @ServiceConnection(name = "redis")
    static GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:8")).withExposedPorts(6379);

    @Autowired GetProduct getProduct;
    @Autowired UpdateProduct updateProduct;
    @MockitoSpyBean ProductCatalog catalog;       // the real Mongo adapter, wrapped so calls can be counted

    private void save(String sku, String name, boolean active) {
        updateProduct.update(new UpdateProduct.Command(sku, name, "laptops", "Test product", Map.of(), active));
    }

    @Test @Order(1)
    void theSecondReadComesFromRedis() {
        save("CACHE-001", "Laptop", true);
        clearInvocations(catalog);                // count only the reads below

        getProduct.details("CACHE-001");
        getProduct.details("CACHE-001");

        verify(catalog, times(1)).findBySku("CACHE-001");
    }

    @Test @Order(2)
    void anUpdateEvictsSoTheNextReadIsFresh() {
        save("CACHE-002", "Old name", true);
        assertThat(getProduct.details("CACHE-002").name()).isEqualTo("Old name");   // now cached

        save("CACHE-002", "New name", true);

        assertThat(getProduct.details("CACHE-002").name()).isEqualTo("New name");
    }

    @Test @Order(3)
    void deactivatingAProductHidesItImmediately() {
        save("CACHE-003", "Soon gone", true);
        getProduct.details("CACHE-003");                                           // now cached

        save("CACHE-003", "Soon gone", false);

        assertThatThrownBy(() -> getProduct.details("CACHE-003")).isInstanceOf(ProductNotFound.class);
    }

    @Test @Order(Integer.MAX_VALUE)               // last: it stops Redis
    void productsStillLoadWhenRedisIsDown() {
        save("CACHE-004", "Survivor", true);

        redis.stop();

        assertThat(getProduct.details("CACHE-004").name()).isEqualTo("Survivor");
    }
}