package com.hofaabasics.storefront.cart;

import com.hofaabasics.platform.money.Money;

public record CartView(String customerId, int itemCount, Money subtotal) {}