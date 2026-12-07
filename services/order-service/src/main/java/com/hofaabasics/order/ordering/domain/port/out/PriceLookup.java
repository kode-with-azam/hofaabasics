package com.hofaabasics.order.ordering.domain.port.out;

import com.hofaabasics.platform.money.Money;
import java.util.Map;
import java.util.Set;

/** Current prices; answered over HTTP by storefront-service's pricing module (Phase 10). Unknown SKUs are absent. */
public interface PriceLookup {
    Map<String, Money> currentPrices(Set<String> skus);
}