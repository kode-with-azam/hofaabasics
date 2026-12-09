package com.hofaabasics.order.ordering.domain;

import java.math.BigDecimal;

/** One tax line: "HST" at 0.13000. */
public record SalesTax(String tax, BigDecimal rate) {}