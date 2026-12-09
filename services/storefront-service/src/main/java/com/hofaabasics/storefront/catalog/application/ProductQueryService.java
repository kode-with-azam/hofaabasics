package com.hofaabasics.storefront.catalog.application;

import com.hofaabasics.storefront.catalog.ProductQueries;
import com.hofaabasics.storefront.catalog.ProductView;
import com.hofaabasics.storefront.catalog.domain.port.ProductCatalog;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class ProductQueryService implements ProductQueries {
    private final ProductCatalog catalog;

    @Override
    public Optional<ProductView> bySku(String sku) {
        return catalog.findBySku(sku).map(p -> new ProductView(p.sku(), p.name(), p.active()));
    }
}