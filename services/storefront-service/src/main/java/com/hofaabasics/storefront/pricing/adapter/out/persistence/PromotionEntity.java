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
@Table(schema = "pricing", name = "promotion")
@SQLRestriction("deleted_at IS NULL")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class PromotionEntity extends AuditedEntity {
    @Id private UUID id;
    private String sku;
    private long saleCents;
    private Instant startsAt;     // included
    private Instant endsAt;       // excluded
    @Version private Long version;
    private Instant deletedAt;
    private String deletedBy;

    static PromotionEntity plan(String sku, long saleCents, Instant startsAt, Instant endsAt) {
        var p = new PromotionEntity();
        p.id = UUID.randomUUID();
        p.sku = sku;
        p.saleCents = saleCents;
        p.startsAt = startsAt;
        p.endsAt = endsAt;
        return p;
    }

    void softDelete(String actor) { deletedAt = Instant.now(); deletedBy = actor; }
}