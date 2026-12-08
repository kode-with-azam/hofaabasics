package com.hofaabasics.storefront.pricing.domain;

import com.hofaabasics.platform.money.Money;

/** Internal to pricing: no other module may import this. */
public record Price(String sku, Money amount) {}