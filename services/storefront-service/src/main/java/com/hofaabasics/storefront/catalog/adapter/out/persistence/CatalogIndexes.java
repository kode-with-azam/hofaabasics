package com.hofaabasics.storefront.catalog.adapter.out.persistence;

import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.PartialIndexFilter;
import org.springframework.data.mongodb.core.index.TextIndexDefinition;
import org.springframework.data.mongodb.core.query.Update;

@Configuration
class CatalogIndexes {

    private static final String OLD_UNIQUE = "ux_products_tenant_sku";

    @Bean
    ApplicationRunner createCatalogIndexes(MongoTemplate mongo) {
        return args -> {
            // 1. documents written before soft delete have no 'deleted' field: give them deleted=false
            mongo.updateMulti(query(where("deleted").exists(false)), Update.update("deleted", false), ProductDocument.class);

            var ops = mongo.indexOps(ProductDocument.class);

            // 2. the old index made the SKU unique among ALL products, deleted ones included
            if (ops.getIndexInfo().stream().anyMatch(i -> OLD_UNIQUE.equals(i.getName()))) {
                ops.dropIndex(OLD_UNIQUE);
            }

            // 3. one LIVE product per SKU per shop; deleted ones do not block re-creating the SKU
            ops.createIndex(new Index().on("tenantId", Sort.Direction.ASC).on("sku", Sort.Direction.ASC)
                    .unique()
                    .partial(PartialIndexFilter.of(where("deleted").is(false)))
                    .named("ux_products_tenant_sku_live"));

            // keyword search: matches in the name count three times as much as in the category
            ops.createIndex(new TextIndexDefinition.TextIndexDefinitionBuilder()
                    .onField("name", 3F).onField("category").build());
        };
    }
}