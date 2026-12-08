package com.hofaabasics.storefront.cart.application;

import com.hofaabasics.platform.money.Money;
import com.hofaabasics.storefront.catalog.ProductQueries;
import com.hofaabasics.storefront.pricing.PriceQueries;

/** Prices a cart line: asks catalog whether the product is sold and pricing for its price. Plain method calls, no HTTP. */
public class CartPricing {
    private final ProductQueries products;
    private final PriceQueries prices;

    public CartPricing(ProductQueries products, PriceQueries prices) {
        this.products = products;
        this.prices = prices;
    }

    public Money lineTotal(String sku, int quantity) {
        boolean sold = products.bySku(sku).map(p -> p.active()).orElse(false);
        if (!sold) throw new IllegalArgumentException("Not for sale: " + sku);
        return prices.currentPrice(sku).orElseThrow().times(quantity);
    }
}