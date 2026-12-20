package com.hofaabasics.notification.order.adapter.in.messaging;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.hofaabasics.notification.order.domain.port.in.NotifyOrderPlacedUseCase;
import com.hofaabasics.notification.order.domain.port.in.NotifyOrderPlacedUseCase.OrderPlacedNotice;
import com.hofaabasics.platform.events.InvalidEventException;
import java.util.List;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Reads order-service's contract (contracts/events/order-service/) into this service's own records. */
@Component
class OrderEventsListener {

    private final JsonMapper json;
    private final NotifyOrderPlacedUseCase notify;

    OrderEventsListener(JsonMapper json, NotifyOrderPlacedUseCase notify) {
        this.json = json;
        this.notify = notify;
    }

    @KafkaListener(topics = "orders.events", groupId = "notification")
    void on(ConsumerRecord<String, String> record) {
        OrderEvent event = json.readValue(record.value(), OrderEvent.class);
        if (!"OrderPlaced".equals(event.eventType())) return;                 // other order events are not ours
        if ("true".equals(header(record, "seed"))) return;                     // generated data never emails (Step 13.8)
        String correlationId = header(record, "correlationId");
        if (correlationId != null) MDC.put("correlationId", correlationId);
        try {
            var p = event.payload();
            if (event.eventId() == null || p == null || p.orderId() == null) {
                throw new InvalidEventException("OrderPlaced needs eventId and payload.orderId");
            }
            int items = p.lines() == null ? 0 : p.lines().stream().mapToInt(Line::quantity).sum();
            notify.orderPlaced(new OrderPlacedNotice(event.eventId(), p.orderId(), p.customerId(),
                    p.currency() == null ? "CAD" : p.currency(), p.totalCents(), items));
        } finally {
            MDC.remove("correlationId");
        }
    }

    private static String header(ConsumerRecord<String, String> record, String name) {
        var h = record.headers().lastHeader(name);
        return h == null ? null : new String(h.value(), UTF_8);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record OrderEvent(UUID eventId, String eventType, int version, Payload payload) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Payload(String orderId, String customerId, String currency, long totalCents, List<Line> lines) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Line(String sku, int quantity) {}
}