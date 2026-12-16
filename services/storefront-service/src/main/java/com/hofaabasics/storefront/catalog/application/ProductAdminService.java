package com.hofaabasics.storefront.catalog.application;

import com.hofaabasics.storefront.catalog.domain.Product;
import com.hofaabasics.storefront.catalog.domain.port.ProductCatalog;
import com.hofaabasics.storefront.catalog.domain.port.in.UpdateProduct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.cache.annotation.CacheEvict;

@Service
@RequiredArgsConstructor
class ProductAdminService implements UpdateProduct {
    private final ProductCatalog catalog;

    @Override
    @CacheEvict(cacheNames = "product", key = "@catalogCacheKeys.of(#cmd.sku())")   // runs after the Mongo write succeeds
    public void update(Command cmd) {                          // Step 5.2 adds @CacheEvict here
        catalog.save(new Product(cmd.sku(), cmd.name(), cmd.category(), cmd.description(),
                cmd.attributes(), cmd.active()));
    }
}