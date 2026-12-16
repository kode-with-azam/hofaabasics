package com.hofaabasics.order.ordering.adapter.out.pricing;

import com.hofaabasics.platform.error.DomainException;
import com.hofaabasics.platform.error.ErrorKind;
import java.util.Map;

public class PricingUnavailable extends DomainException {
    public PricingUnavailable() {
        super("DEPENDENCY_UNAVAILABLE", ErrorKind.UNAVAILABLE, "Prices are unavailable right now", Map.of());
    }
}