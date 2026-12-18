package com.hofaabasics.inventory.stock.adapter.in.messaging;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.stream.Collectors.toMap;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.hofaabasics.inventory.stock.domain.port.in.ReserveStockUseCase;
import com.hofaabasics.inventory.stock.domain.port.out.ProcessedEvents;
import com.hofaabasics.platform.events.InvalidEventException;
import java.util.List;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** Reads order-service's contract (contracts/events/order-service/) into this service's own records. */
@Component
class OrderEventsListener {

    static final String CONSUMER = "inventory.reserve-stock";
    private static final Logger log = LoggerFactory.getLogger(OrderEventsListener.class);

    private final JsonMapper json;
    private final ProcessedEvents processed;
    private final ReserveStockUseCase reserveStock;

    OrderEventsListener(JsonMapper json, ProcessedEvents processed, ReserveStockUseCase reserveStock) {
        this.json = json;
        this.processed = processed;
        this.reserveStock = reserveStock;
    }

    @KafkaListener(topics = "orders.events", groupId = "inventory")
    @Transactional          // processed_event row + reservation: one commit; the Kafka offset is committed after it
    void on(ConsumerRecord<String, String> record) {
        OrderEvent event = json.readValue(record.value(), OrderEvent.class);
        if (!"OrderPlaced".equals(event.eventType())) return;            // other order events are not ours
        validate(event);                                                  // bad data -> InvalidEventException -> DLQ at once
        var header = record.headers().lastHeader("correlationId");
        if (header != null) MDC.put("correlationId", new String(header.value(), UTF_8));
        try {
            if (!processed.firstTime(CONSUMER, event.eventId())) {
                log.info("Duplicate {} for order {} ignored", event.eventId(), event.aggregateId());
                return;
            }
            var quantities = event.payload().lines().stream()
                    .collect(toMap(OrderEvent.Line::sku, OrderEvent.Line::quantity, Integer::sum));
            var result = reserveStock.reserve(UUID.fromString(event.payload().orderId()), quantities);
            log.info("Order {} (partition {}): {}", event.payload().orderId(), record.partition(),
                result.reserved() ? "reserved" : "rejected, short of " + result.shortSkus());
        } finally {
            MDC.remove("correlationId");
        }
    }

    /** This service's own view of the contract: only the fields it needs; anything new is ignored. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record OrderEvent(UUID eventId, String eventType, int version, String aggregateId, Payload payload) {
        @JsonIgnoreProperties(ignoreUnknown = true) record Payload(String orderId, List<Line> lines) {}
        @JsonIgnoreProperties(ignoreUnknown = true) record Line(String sku, int quantity) {}
    }

    /** Fields this consumer cannot work without. A failure here is permanent, so it goes to the DLQ without retries. */
    private static void validate(OrderEvent event) {
        if (event.eventId() == null || event.payload() == null || event.payload().orderId() == null
                || event.payload().lines() == null || event.payload().lines().isEmpty()) {
            throw new InvalidEventException("OrderPlaced needs eventId, payload.orderId and at least one line");
        }
        try {
            UUID.fromString(event.payload().orderId());
        } catch (IllegalArgumentException e) {
            throw new InvalidEventException("payload.orderId is not a UUID: " + event.payload().orderId());
        }
        for (OrderEvent.Line line : event.payload().lines()) {
            if (line.sku() == null || line.sku().isBlank() || line.quantity() <= 0) {
                throw new InvalidEventException("Invalid line " + line);
            }
        }
    }
}