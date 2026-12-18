package com.hofaabasics.inventory.stock.domain.port.out;

import java.util.UUID;

public interface ProcessedEvents {
    /** True the first time this consumer sees this event; false for every redelivery. */
    boolean firstTime(String consumer, UUID eventId);
}