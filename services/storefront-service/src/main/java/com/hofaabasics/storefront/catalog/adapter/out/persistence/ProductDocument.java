package com.hofaabasics.storefront.catalog.adapter.out.persistence;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.*;
import org.springframework.data.mongodb.core.mapping.Document;

/** One document per product per shop in the "products" collection. */
@Document("products")
@Getter @Setter(AccessLevel.PACKAGE) @NoArgsConstructor(access = AccessLevel.PROTECTED)
class ProductDocument {
    @Id private String id;                       // MongoDB's own id; the business key is (tenantId, sku)
    private String tenantId;
    private String sku;
    private String name;
    private String category;
    private String description;
    private Map<String, String> attributes = new HashMap<>();
    private boolean active;
    private boolean deleted;                     // always written (true/false), so the partial unique index can filter on it
    private Instant deletedAt;
    private String deletedBy;
    @Version private Long version;               // optimistic locking, like the SQL tables
    @CreatedDate private Instant createdAt;
    @CreatedBy private String createdBy;
    @LastModifiedDate private Instant updatedAt;
    @LastModifiedBy private String updatedBy;
    void softDelete(String actor) { deleted = true;  deletedAt = Instant.now(); deletedBy = actor; }
    void restore()                { deleted = false; deletedAt = null;          deletedBy = null; }
}