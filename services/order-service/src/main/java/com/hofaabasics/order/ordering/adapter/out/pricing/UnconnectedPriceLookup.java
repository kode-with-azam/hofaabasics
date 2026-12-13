package com.hofaabasics.order.ordering.adapter.out.pricing;

import com.hofaabasics.order.ordering.domain.port.out.PriceLookup;
import com.hofaabasics.platform.money.Money;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * TEMPORARY until Phase 7, where this becomes an HTTP client to storefront-service's pricing API
 * with a circuit breaker. It refuses instead of guessing: checkout must never charge an invented price.
 */
@Component
class UnconnectedPriceLookup implements PriceLookup {
    @Override
    public Map<String, Money> currentPrices(Set<String> skus) {
        throw new PricingNotConnected();
    }
}