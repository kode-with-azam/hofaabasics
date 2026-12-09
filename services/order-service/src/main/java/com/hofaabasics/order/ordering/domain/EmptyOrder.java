package com.hofaabasics.order.ordering.domain;

import com.hofaabasics.platform.error.DomainException;
import com.hofaabasics.platform.error.ErrorKind;
import java.util.Map;

/** 422: a well-formed request the business rules refuse. */
public final class EmptyOrder extends DomainException {
    public EmptyOrder() {
        super("EMPTY_ORDER", ErrorKind.UNPROCESSABLE, "An order needs at least one line", Map.of());
    }
}