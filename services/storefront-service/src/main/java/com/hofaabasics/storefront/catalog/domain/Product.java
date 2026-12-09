package com.hofaabasics.storefront.catalog.domain;

import java.util.Map;

/** A product as the catalog sees it. Prices are not here: the pricing module owns them. */
public record Product(String sku, String name, String category, String description,
                      Map<String, String> attributes, boolean active) {
    public Product {
        if (sku == null || sku.isBlank()) throw new IllegalArgumentException("sku is required");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("name is required");
        attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
    }
}