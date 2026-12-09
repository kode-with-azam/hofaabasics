package com.hofaabasics.storefront.pricing.adapter.out.persistence;

import com.hofaabasics.platform.tenant.TenantContext;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class PriceRecycleBin {

    private final PriceJpaRepository prices;

    PriceRecycleBin(PriceJpaRepository prices) { this.prices = prices; }

    /** Returns false if there is no deleted price with that id. A live copy of the same SKU throws DataIntegrityViolationException. */
    @Transactional
    boolean restore(UUID id) {
        if (prices.unhide(id, TenantContext.current()) == 0) return false;   // native: visible again
        prices.findById(id).orElseThrow().clearDeletion();                  // JPA: history row, updated_by, version + 1
        return true;                                                         // saved at commit (dirty checking), no save() needed
    }
}