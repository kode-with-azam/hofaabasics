package com.hofaabasics.notification.order.domain.port.in;

import java.util.UUID;

public interface NotifyOrderPlacedUseCase {

    /** True if an email was sent; false if this event was already handled. */
    boolean orderPlaced(OrderPlacedNotice notice);

    record OrderPlacedNotice(UUID eventId, String orderId, String customerId, String currency, long totalCents, int items) {}
}