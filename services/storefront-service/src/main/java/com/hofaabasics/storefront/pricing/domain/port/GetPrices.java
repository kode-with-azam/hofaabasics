package com.hofaabasics.storefront.pricing.domain.port.in;

import com.hofaabasics.platform.money.Money;
import java.util.Map;
import java.util.Set;

public interface GetPrices {
    /** Current price of each known SKU; unknown SKUs are absent from the map. */
    Map<String, Money> current(Set<String> skus);
}