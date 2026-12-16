package com.hofaabasics.order.ordering.domain;

import com.hofaabasics.platform.error.DomainException;
import com.hofaabasics.platform.error.ErrorKind;
import java.util.Map;

/** Also used when the order exists but belongs to someone else: never reveal other customers' orders. */
public class OrderNotFound extends DomainException {
    public OrderNotFound() {
        super("ORDER_NOT_FOUND", ErrorKind.NOT_FOUND, "Order not found", Map.of());
    }
}