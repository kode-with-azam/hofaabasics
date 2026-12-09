package com.hofaabasics.storefront.catalog.adapter.out.persistence;

import com.hofaabasics.platform.error.ConstraintCodes;
import java.util.Map;
import org.springframework.stereotype.Component;

/** The catalog module's MongoDB index names and the error codes they mean. */
@Component
class CatalogConstraintCodes implements ConstraintCodes {
    @Override
    public Map<String, String> codes() {
        return Map.of("ux_products_tenant_sku_live", "SKU_EXISTS");
    }
}