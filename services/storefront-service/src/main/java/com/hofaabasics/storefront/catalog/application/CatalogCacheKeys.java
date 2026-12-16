package com.hofaabasics.storefront.catalog.application;

import com.hofaabasics.platform.tenant.TenantContext;
import org.springframework.stereotype.Component;

/** Every cached value belongs to one shop: the tenant is part of the key, so shops never see each other's entries. */
@Component("catalogCacheKeys")
public class CatalogCacheKeys {
    public String of(String sku) {
        return TenantContext.current() + ":" + sku;
    }
}