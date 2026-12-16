package com.hofaabasics.storefront.pricing.domain.port.in;

public interface SetListPrice {
    /** Creates the price row if the SKU has none, otherwise changes its list price. */
    void set(String sku, long listCents);
}