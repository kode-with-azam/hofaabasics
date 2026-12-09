package com.hofaabasics.storefront.catalog.adapter.out.persistence;

import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

interface ProductMongoRepository extends MongoRepository<ProductDocument, String> {
    Optional<ProductDocument> findByTenantIdAndSku(String tenantId, String sku);
}