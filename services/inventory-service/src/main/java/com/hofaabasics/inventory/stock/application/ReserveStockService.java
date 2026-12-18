package com.hofaabasics.inventory.stock.application;

import com.hofaabasics.inventory.stock.domain.port.in.ReserveStockUseCase;
import com.hofaabasics.inventory.stock.domain.port.out.StockLedger;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ReserveStockService implements ReserveStockUseCase {

    private final StockLedger stock;

    ReserveStockService(StockLedger stock) { this.stock = stock; }

    @Override
    @Transactional
    public Result reserve(UUID orderId, Map<String, Integer> quantitiesBySku) {
        Map<String, Integer> available = stock.lockAvailable(quantitiesBySku.keySet());
        List<String> shortSkus = quantitiesBySku.entrySet().stream()
                .filter(line -> available.getOrDefault(line.getKey(), 0) < line.getValue())
                .map(Map.Entry::getKey).sorted().toList();
        if (!shortSkus.isEmpty()) {
            stock.recordRejected(orderId, quantitiesBySku);      // remembered, nothing taken
            return Result.shortOf(shortSkus);
        }
        stock.reserve(orderId, quantitiesBySku);
        return Result.ok();
    }
}