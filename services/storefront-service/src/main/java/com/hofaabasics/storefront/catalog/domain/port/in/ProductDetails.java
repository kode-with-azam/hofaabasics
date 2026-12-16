package com.hofaabasics.storefront.catalog.domain.port.in;

import java.util.Map;

/** What the product page shows. Plain data: safe to cache (Phase 5), never the Mongo document. */
public record ProductDetails(String sku, String name, String category, String description,
                             Map<String, String> attributes) {}