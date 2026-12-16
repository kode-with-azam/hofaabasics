package com.hofaabasics.storefront.pricing.adapter.out.persistence;

import java.util.List;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

// Extends Repository (not JpaRepository), so there is no delete(), deleteById() or deleteAll() to call by mistake
interface PriceJpaRepository extends Repository<PriceEntity, UUID> {

    Optional<PriceEntity> findBySku(String sku);   // live rows only (@SQLRestriction), current tenant only (@TenantId)

    Optional<PriceEntity> findById(UUID id);       // live rows only

    PriceEntity save(PriceEntity p);

    // The recycle bin. Native SQL skips BOTH @SQLRestriction and @TenantId, so the tenant filter is written by hand.
    @Query(value = "SELECT * FROM pricing.price WHERE deleted_at IS NOT NULL AND tenant_id = :tenant",
           nativeQuery = true)
    List<PriceEntity> findDeleted(@Param("tenant") String tenant);

    // 1st half of restore: only native SQL can reach a deleted row. It makes the row visible again and
    // changes nothing else; PriceRecycleBin then finishes through JPA so Envers, auditing and @Version all see it.
    // clearAutomatically: forget anything JPA cached before this UPDATE.
    @Modifying(clearAutomatically = true)
    @Query(value = "UPDATE pricing.price SET deleted_at = NULL WHERE id = :id AND tenant_id = :tenant AND deleted_at IS NOT NULL",
           nativeQuery = true)
    int unhide(@Param("id") UUID id, @Param("tenant") String tenant);

    List<PriceEntity> findBySkuIn(Collection<String> skus);   // live rows, current tenant
}