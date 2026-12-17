package com.hofaabasics.order.ordering.application;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.hofaabasics.order.ordering.domain.IdempotencyKeyReused;
import com.hofaabasics.order.ordering.domain.OrderId;
import com.hofaabasics.order.ordering.domain.port.in.PlaceOrderCommand;
import com.hofaabasics.order.ordering.domain.port.in.PlaceOrderOnceUseCase;
import com.hofaabasics.order.ordering.domain.port.in.PlaceOrderUseCase;
import com.hofaabasics.order.ordering.domain.port.out.IdempotencyKeys;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.TreeMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class PlaceOrderOnceService implements PlaceOrderOnceUseCase {

    private final PlaceOrderUseCase placeOrder;
    private final IdempotencyKeys keys;

    PlaceOrderOnceService(PlaceOrderUseCase placeOrder, IdempotencyKeys keys) {
        this.placeOrder = placeOrder;
        this.keys = keys;
    }

    @Override
    @Transactional          // key row, order and outbox row: one commit, or none of them
    public Placed place(PlaceOrderCommand command, String idempotencyKey) {
        String hash = hashOf(command);
        var previous = keys.claim(command.customerId(), idempotencyKey, hash);
        if (previous.isPresent()) {
            if (!previous.get().requestHash().equals(hash)) throw new IdempotencyKeyReused();
            return new Placed(previous.get().orderId(), true);              // a retry: same answer, nothing new
        }
        OrderId id = placeOrder.place(command);                              // joins this transaction
        keys.complete(command.customerId(), idempotencyKey, id);
        return new Placed(id, false);
    }

    /** The same lines in any order give the same hash: {LAP-001=1, MOU-001=2}. */
    static String hashOf(PlaceOrderCommand command) {
        String canonical = new TreeMap<>(command.quantitiesBySku()).toString();
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is part of every JDK", e);
        }
    }
}