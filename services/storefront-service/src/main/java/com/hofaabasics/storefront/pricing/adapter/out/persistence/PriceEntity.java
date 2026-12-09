package com.hofaabasics.storefront.pricing.adapter.out.persistence;

import com.hofaabasics.platform.data.AuditedEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.SQLRestriction;

@Entity
@Table(schema = "pricing", name = "price")
@SQLRestriction("deleted_at IS NULL")   // Hibernate adds this to every JPA query and lazy load
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class PriceEntity extends AuditedEntity {
    @Id private UUID id;
    private String sku;
    private long listCents;
    private Long saleCents;
    @Version private Long version;      // Long, not long: null tells Spring Data "new row, INSERT" (same as OrderEntity)
    private Instant deletedAt;
    private String deletedBy;

    static PriceEntity create(String sku, long listCents) {
        var p = new PriceEntity();
        p.id = UUID.randomUUID();
        p.sku = sku;
        p.listCents = listCents;
        return p;
    }

    void softDelete(String actor) { deletedAt = Instant.now(); deletedBy = actor; }
    
}