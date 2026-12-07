package com.hofaabasics.order.ordering.domain;

import com.hofaabasics.platform.money.Money;

public record OrderLine(String sku, int quantity, Money unitPrice) {
    public OrderLine {
        if (sku == null || sku.isBlank()) throw new IllegalArgumentException("sku is required");
        if (quantity < 1) throw new IllegalArgumentException("quantity must be at least 1");
        if (unitPrice == null || unitPrice.isNegative()) throw new IllegalArgumentException("unit price must be zero or more");
    }

    public Money subtotal() { return unitPrice.times(quantity); }
}