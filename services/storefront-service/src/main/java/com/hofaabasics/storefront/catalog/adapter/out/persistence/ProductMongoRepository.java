package com.hofaabasics.storefront.catalog.adapter.out.persistence;

import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

interface ProductMongoRepository extends MongoRepository<ProductDocument, String> {

    // Same method name as before, so ProductCatalogAdapter needs no change, but now it returns live products only
    @Query("{ 'tenantId': ?0, 'sku': ?1, 'deleted': false }")
    Optional<ProductDocument> findByTenantIdAndSku(String tenantId, String sku);

    // The recycle bin
    @Query("{ 'tenantId': ?0, 'deleted': true }")
    List<ProductDocument> findDeleted(String tenantId);
}