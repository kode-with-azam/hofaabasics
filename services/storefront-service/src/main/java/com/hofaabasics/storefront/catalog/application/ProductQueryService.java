package com.hofaabasics.storefront.catalog.application;

import com.hofaabasics.storefront.catalog.ProductQueries;
import com.hofaabasics.storefront.catalog.ProductView;
import com.hofaabasics.storefront.catalog.domain.Product;
import com.hofaabasics.storefront.catalog.domain.ProductNotFound;
import com.hofaabasics.storefront.catalog.domain.port.ProductCatalog;
import com.hofaabasics.storefront.catalog.domain.port.in.GetProduct;
import com.hofaabasics.storefront.catalog.domain.port.in.ProductDetails;

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class ProductQueryService implements ProductQueries, GetProduct {
    private final ProductCatalog catalog;

    @Override
    public Optional<ProductView> bySku(String sku) {
        return catalog.findBySku(sku).map(p -> new ProductView(p.sku(), p.name(), p.active()));
    }

    @Override
    public ProductDetails details(String sku) {                // the product page; cached in Step 5.2
        return catalog.findBySku(sku)
                .filter(Product::active)
                .map(p -> new ProductDetails(p.sku(), p.name(), p.category(), p.description(), p.attributes()))
                .orElseThrow(() -> new ProductNotFound(sku));
    }
}