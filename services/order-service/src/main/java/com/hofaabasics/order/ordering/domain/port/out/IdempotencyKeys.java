package com.hofaabasics.order.ordering.domain.port.out;

import com.hofaabasics.order.ordering.domain.CustomerId;
import com.hofaabasics.order.ordering.domain.OrderId;
import java.util.Optional;

public interface IdempotencyKeys {
    /** Claims the key for this caller. Empty = new key, go ahead. Present = an earlier request already used it.
     *  If another transaction holds the same key, this waits until that transaction ends. */
    Optional<Previous> claim(CustomerId customer, String key, String requestHash);

    void complete(CustomerId customer, String key, OrderId result);

    record Previous(String requestHash, OrderId orderId) {}
}