package com.hofaabasics.storefront.catalog.adapter.in.web;

import com.hofaabasics.storefront.catalog.domain.port.in.GetProduct;
import com.hofaabasics.storefront.catalog.domain.port.in.ProductDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** Public: anonymous shoppers may read products (hofaa.security.public-get-paths). */
@RestController
@RequiredArgsConstructor
class ProductController {
    private final GetProduct getProduct;

    @GetMapping("/api/products/{sku}")
    ProductDetails product(@PathVariable String sku) {
        return getProduct.details(sku);
    }
}