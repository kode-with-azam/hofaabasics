package com.hofaabasics.order.ordering.adapter.out.pricing;

import com.hofaabasics.platform.error.DomainException;
import com.hofaabasics.platform.error.ErrorKind;
import java.util.Map;

/** 503: pricing is a dependency that is not reachable (here: not connected yet). */
class PricingNotConnected extends DomainException {
    PricingNotConnected() {
        super("DEPENDENCY_UNAVAILABLE", ErrorKind.UNAVAILABLE,
              "Prices are not available right now; please try again later", Map.of());
    }
}