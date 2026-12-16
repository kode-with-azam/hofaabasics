package com.hofaabasics.storefront.catalog.domain.port.in;

public interface GetProduct {
    /** The active product with this SKU; throws ProductNotFound otherwise (unknown and inactive look the same). */
    ProductDetails details(String sku);
}