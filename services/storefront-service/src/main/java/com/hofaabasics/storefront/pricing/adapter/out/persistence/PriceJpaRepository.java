package com.hofaabasics.storefront.pricing.adapter.out.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

// Extends Repository (not JpaRepository), so there is no delete(), deleteById() or deleteAll() to call by mistake
interface PriceJpaRepository extends Repository<PriceEntity, UUID> {

    Optional<PriceEntity> findBySku(String sku);   // live rows only (@SQLRestriction), current tenant only (@TenantId)

    PriceEntity save(PriceEntity p);

    // The recycle bin. Native SQL skips BOTH @SQLRestriction and @TenantId,
    // so the tenant filter must be written by hand here.
    @Query(value = "SELECT * FROM pricing.price WHERE deleted_at IS NOT NULL AND tenant_id = :tenant",
           nativeQuery = true)
    List<PriceEntity> findDeleted(@Param("tenant") String tenant);

    // Restore must be native too: JPA cannot even load a deleted row to update it.
    // Native SQL also skips JPA auditing and @Version, so set updated_* and bump version by hand.
    // Returns 1 if restored, 0 if no deleted row with that id exists for this tenant.
    @Transactional
    @Modifying
    @Query(value = """
            UPDATE pricing.price
               SET deleted_at = NULL, deleted_by = NULL,
                   updated_at = now(), updated_by = :actor, version = version + 1
             WHERE id = :id AND tenant_id = :tenant AND deleted_at IS NOT NULL
            """, nativeQuery = true)
    int restore(@Param("id") UUID id, @Param("tenant") String tenant, @Param("actor") String actor);
}