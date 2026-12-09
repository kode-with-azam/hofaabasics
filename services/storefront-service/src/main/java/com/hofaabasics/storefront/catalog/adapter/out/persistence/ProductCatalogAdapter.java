package com.hofaabasics.storefront.catalog.adapter.out.persistence;

import com.hofaabasics.platform.tenant.TenantContext;
import com.hofaabasics.storefront.catalog.domain.Product;
import com.hofaabasics.storefront.catalog.domain.port.ProductCatalog;
import java.util.HashMap;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** MongoDB has no @TenantId, so every query names the tenant itself (Phase S1 adds a safety net). */
@Component
@RequiredArgsConstructor
class ProductCatalogAdapter implements ProductCatalog {
    private final ProductMongoRepository repo;

    @Override
    public Optional<Product> findBySku(String sku) {
        return repo.findByTenantIdAndSku(TenantContext.current(), sku).map(ProductCatalogAdapter::toDomain);
    }

    @Override
    public void save(Product product) {
        String tenant = TenantContext.current();
        ProductDocument doc = repo.findByTenantIdAndSku(tenant, product.sku()).orElseGet(() -> {
            var fresh = new ProductDocument();
            fresh.setTenantId(tenant);
            fresh.setSku(product.sku());
            return fresh;
        });
        doc.setName(product.name());
        doc.setCategory(product.category());
        doc.setDescription(product.description());
        doc.setAttributes(new HashMap<>(product.attributes()));
        doc.setActive(product.active());
        repo.save(doc);
    }

    private static Product toDomain(ProductDocument d) {
        return new Product(d.getSku(), d.getName(), d.getCategory(), d.getDescription(), d.getAttributes(), d.isActive());
    }
}