package com.hofaabasics.storefront.catalog;

/** What other modules may know about a product. */
public record ProductView(String sku, String name, boolean active) {}