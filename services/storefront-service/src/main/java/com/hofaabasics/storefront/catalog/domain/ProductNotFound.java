package com.hofaabasics.storefront.catalog.domain;

import java.util.Map;

import com.hofaabasics.platform.error.DomainException;
import com.hofaabasics.platform.error.ErrorKind;

public class ProductNotFound extends DomainException {
    public ProductNotFound(String sku) {
        super("PRODUCT_NOT_FOUND", ErrorKind.NOT_FOUND, "No product with SKU " + sku, Map.of());
    }
}