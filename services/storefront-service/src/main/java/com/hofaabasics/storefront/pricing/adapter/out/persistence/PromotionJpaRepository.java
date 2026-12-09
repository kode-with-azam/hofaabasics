package com.hofaabasics.storefront.pricing.adapter.out.persistence;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

interface PromotionJpaRepository extends Repository<PromotionEntity, UUID> {

    PromotionEntity save(PromotionEntity p);

    // JPQL, not native: Hibernate adds the tenant filter and "deleted_at IS NULL" for us.
    // At most one row can match, because the exclusion constraint forbids overlaps.
    @Query("select p from PromotionEntity p where p.sku = :sku and p.startsAt <= :at and p.endsAt > :at")
    Optional<PromotionEntity> findActive(@Param("sku") String sku, @Param("at") Instant at);
}