package com.hofaabasics.order.ordering.domain;

import com.hofaabasics.platform.error.DomainException;
import com.hofaabasics.platform.error.ErrorKind;
import java.util.Map;

public class IdempotencyKeyReused extends DomainException {
    public IdempotencyKeyReused() {
        super("IDEMPOTENCY_KEY_REUSED", ErrorKind.UNPROCESSABLE,
              "This Idempotency-Key was already used for a different order; send a new key for a new order", Map.of());
    }
}