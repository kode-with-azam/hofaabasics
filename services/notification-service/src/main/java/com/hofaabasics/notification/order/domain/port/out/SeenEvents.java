package com.hofaabasics.notification.order.domain.port.out;

import java.util.UUID;

public interface SeenEvents {
    boolean firstTime(UUID eventId);     // true only for the first delivery of this event
    void forget(UUID eventId);           // after a failed send, so a retry may try again
}