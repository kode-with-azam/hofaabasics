package com.hofaabasics.inventory.stock.domain.port.in;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface ReserveStockUseCase {
    /** All lines or none. A shortage is a normal result (REJECTED), never an exception. */
    Result reserve(UUID orderId, Map<String, Integer> quantitiesBySku);

    record Result(boolean reserved, List<String> shortSkus) {
        public static Result ok() { return new Result(true, List.of()); }
        public static Result shortOf(List<String> skus) { return new Result(false, List.copyOf(skus)); }
    }
}