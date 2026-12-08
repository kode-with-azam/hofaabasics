package com.hofaabasics.storefront.catalog;

import java.util.Optional;

/** catalog's public API: other modules call this, never catalog's internals. */
public interface ProductQueries {
    Optional<ProductView> bySku(String sku);
}