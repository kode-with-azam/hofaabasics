package com.hofaabasics.inventory.stock.domain.port.out;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

public interface StockLedger {
    /** Locks the stock rows for these SKUs until the transaction ends and returns what is available. Missing SKUs are absent. */
    Map<String, Integer> lockAvailable(Set<String> skus);
    void reserve(UUID orderId, Map<String, Integer> quantitiesBySku);
    void recordRejected(UUID orderId, Map<String, Integer> quantitiesBySku);
}