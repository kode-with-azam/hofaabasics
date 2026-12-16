package com.hofaabasics.storefront.catalog.domain.port.in;

import java.util.Map;

public interface UpdateProduct {
    /** Creates the product if the SKU is new, otherwise replaces its fields. */
    void update(Command cmd);

    record Command(String sku, String name, String category, String description,
                   Map<String, String> attributes, boolean active) {}
}