package com.hofaabasics.order.ordering.domain;

import com.hofaabasics.platform.error.DomainException;
import com.hofaabasics.platform.error.ErrorKind;
import java.util.Map;

public final class UnknownProduct extends DomainException {
    public UnknownProduct(String sku) {
        super("UNKNOWN_PRODUCT", ErrorKind.UNPROCESSABLE, "Unknown product: " + sku, Map.of("sku", sku));
    }
}