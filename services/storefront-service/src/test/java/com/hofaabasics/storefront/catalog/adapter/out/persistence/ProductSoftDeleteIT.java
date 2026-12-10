package com.hofaabasics.storefront.catalog.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.IndexInfo;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import com.hofaabasics.platform.error.ConstraintErrors;
import com.hofaabasics.storefront.catalog.adapter.out.persistence.ProductDocument;
import com.hofaabasics.storefront.catalog.adapter.out.persistence.ProductMongoRepository;

@SpringBootTest(properties = "STOREFRONT_DB_PASSWORD=not-used-in-tests")
@Testcontainers
class ProductSoftDeleteIT {

    @Container @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer(
            DockerImageName.parse("pgvector/pgvector:pg18").asCompatibleSubstituteFor("postgres"));

    @Container @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:8.0");

    @Autowired ProductMongoRepository products;
    @Autowired MongoTemplate template;
    @Autowired ConstraintErrors constraintErrors;   // import com.hofaabasics.platform.error.ConstraintErrors
    
    @BeforeEach
    void clean() { products.deleteAll(); }   // removes documents, keeps the indexes

    private static ProductDocument product(String sku) {
        var p = new ProductDocument();
        p.setTenantId("hofaa");
        p.setSku(sku);
        p.setName("Shirt " + sku);
        p.setCategory("shirts");
        p.setActive(true);
        return p;
    }

    @Test
    void onlyThePartialUniqueIndexExists() {
        var names = template.indexOps(ProductDocument.class).getIndexInfo().stream().map(IndexInfo::getName).toList();
        assertThat(names).contains("ux_products_tenant_sku_live").doesNotContain("ux_products_tenant_sku");
    }

    @Test
    void deletedProductIsHiddenButStillStored() {
        var p = products.save(product("SKU-1"));
        p.softDelete("admin-1");
        products.save(p);

        assertThat(products.findByTenantIdAndSku("hofaa", "SKU-1")).isEmpty();
        assertThat(products.count()).isEqualTo(1);
        assertThat(products.findDeleted("hofaa")).singleElement()
                .extracting(ProductDocument::getDeletedBy).isEqualTo("admin-1");
    }

    @Test
    void restoreBringsItBack() {
        var p = products.save(product("SKU-1"));
        p.softDelete("admin-1");
        products.save(p);

        var deleted = products.findDeleted("hofaa").getFirst();
        deleted.restore();
        products.save(deleted);

        assertThat(products.findByTenantIdAndSku("hofaa", "SKU-1")).isPresent();
        assertThat(products.findDeleted("hofaa")).isEmpty();
    }

    @Test
    void aDeletedSkuCanBeCreatedAgain() {
        var old = products.save(product("SKU-1"));
        old.softDelete("admin-1");
        products.save(old);

        products.save(product("SKU-1"));

        assertThat(products.findByTenantIdAndSku("hofaa", "SKU-1")).isPresent();
        assertThat(products.count()).isEqualTo(2);
    }

    @Test
    void restoringIsRefusedWhileALiveCopyExists() {
        var old = products.save(product("SKU-1"));
        old.softDelete("admin-1");
        products.save(old);
        products.save(product("SKU-1"));

        var deleted = products.findDeleted("hofaa").getFirst();
        deleted.restore();

        assertThatThrownBy(() -> products.save(deleted)).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void theRealMongoDuplicateMapsToItsCode() {
        products.save(product("SKU-1"));

        var error = catchThrowable(() -> products.save(product("SKU-1")));

        assertThat(constraintErrors.codeFor(error)).isEqualTo("SKU_EXISTS");
    }
}