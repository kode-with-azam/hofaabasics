package com.hofaabasics.storefront.catalog.adapter.out.persistence;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.TextIndexDefinition;

@Configuration
class CatalogIndexes {

    @Bean
    ApplicationRunner createCatalogIndexes(MongoTemplate mongo) {
        return args -> {
            var ops = mongo.indexOps(ProductDocument.class);
            // one product per SKU per shop; two shops may both sell SKU-1
            ops.createIndex(new Index().on("tenantId", Sort.Direction.ASC).on("sku", Sort.Direction.ASC)
                    .unique().named("ux_products_tenant_sku"));
            // keyword search: matches in the name count three times as much as in the category
            ops.createIndex(new TextIndexDefinition.TextIndexDefinitionBuilder()
                    .onField("name", 3F).onField("category").build());
        };
    }
}