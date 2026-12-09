package com.hofaabasics.storefront.catalog.domain.port;

import com.hofaabasics.storefront.catalog.domain.Product;
import java.util.Optional;

public interface ProductCatalog {
    Optional<Product> findBySku(String sku);
    void save(Product product);
}