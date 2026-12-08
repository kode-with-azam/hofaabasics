package com.hofaabasics.storefront.pricing;

import com.hofaabasics.platform.money.Money;
import java.util.Optional;

/** pricing's public API. The pricing module is the source of truth for prices. */
public interface PriceQueries {
    Optional<Money> currentPrice(String sku);
}