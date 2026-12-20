package com.hofaabasics.payment.charging.adapter.in.messaging;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.hofaabasics.payment.charging.domain.port.in.ChargeOrderUseCase;
import com.hofaabasics.payment.charging.domain.port.in.ChargeOrderUseCase.OrderToCharge;
import com.hofaabasics.platform.events.InvalidEventException;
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
    private final ChargeOrderUseCase charge;

    OrderEventsListener(JsonMapper json, ChargeOrderUseCase charge) {
        this.json = json;
        this.charge = charge;
    }

    @KafkaListener(topics = "orders.events", groupId = "payment")
    void on(ConsumerRecord<String, String> record) {
        OrderEvent event = json.readValue(record.value(), OrderEvent.class);
        if (!"OrderPlaced".equals(event.eventType())) return;
        var h = record.headers().lastHeader("correlationId");
        if (h != null) MDC.put("correlationId", new String(h.value(), UTF_8));
        try {
            var p = event.payload();
            if (p == null || p.orderId() == null || p.customerId() == null || p.totalCents() <= 0) {
                throw new InvalidEventException("OrderPlaced needs orderId, customerId and a positive totalCents");
            }
            charge.charge(new OrderToCharge(UUID.fromString(p.orderId()), p.customerId(),
                    p.currency() == null ? "CAD" : p.currency(), p.totalCents()));
        } finally {
            MDC.remove("correlationId");
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record OrderEvent(String eventType, Payload payload) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Payload(String orderId, String customerId, String currency, long totalCents) {}
}