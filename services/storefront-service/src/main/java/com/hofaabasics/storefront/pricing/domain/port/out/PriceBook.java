package com.hofaabasics.storefront.pricing.domain.port.out;

import com.hofaabasics.platform.money.Money;
import java.time.Instant;
import java.util.Map;
import java.util.Set;

/** Where prices live. The persistence adapter decides how list, sale and promotion combine. */
public interface PriceBook {
    Map<String, Money> currentPrices(Set<String> skus, Instant at);
    void setListPrice(String sku, long listCents);
}