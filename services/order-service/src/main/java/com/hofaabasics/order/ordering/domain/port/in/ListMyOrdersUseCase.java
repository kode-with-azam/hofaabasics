package com.hofaabasics.order.ordering.domain.port.in;

import com.hofaabasics.order.ordering.domain.CustomerId;
import com.hofaabasics.order.ordering.domain.OrderSummaryPage;

public interface ListMyOrdersUseCase {
    OrderSummaryPage list(CustomerId customer, String cursor, int size);
}