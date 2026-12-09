package com.hofaabasics.storefront.pricing.adapter.out.persistence;

import com.hofaabasics.platform.error.ConstraintCodes;
import java.util.Map;
import org.springframework.stereotype.Component;

/** The pricing module's constraint names and the error codes they mean. */
@Component
class PricingConstraintCodes implements ConstraintCodes {
    @Override
    public Map<String, String> codes() {
        return Map.of(
                "ux_price_live",           "SKU_EXISTS",
                "ex_promotion_no_overlap", "PROMOTION_OVERLAPS",
                "ck_promotion_period",     "PROMOTION_PERIOD_INVALID");
    }
}