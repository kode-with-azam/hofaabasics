package com.hofaabasics.order.ordering.domain;

import java.util.List;

/** nextCursor is null on the last page. */
public record OrderSummaryPage(List<OrderSummary> items, String nextCursor) {}