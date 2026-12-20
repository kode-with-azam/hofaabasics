package com.hofaabasics.notification.order.adapter.in.messaging;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import com.hofaabasics.notification.order.domain.port.in.NotifyOrderPlacedUseCase.OrderPlacedNotice;
import java.util.ArrayList;
import java.util.List;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class OrderEventsListenerTest {

    private final List<OrderPlacedNotice> notices = new ArrayList<>();
    private final OrderEventsListener listener = new OrderEventsListener(JsonMapper.builder().build(),
            notice -> notices.add(notice));

    private static final String PLACED = """
        {"eventId":"6f1c2a9e-4b7d-4c1e-9a3f-2d8e5b6c7a10","eventType":"OrderPlaced","version":1,
         "occurredAt":"2026-12-19T23:40:12Z","aggregateId":"8f3c2a10-1111-4b7d-9a3f-2d8e5b6c7a10",
         "payload":{"orderId":"8f3c2a10-1111-4b7d-9a3f-2d8e5b6c7a10","customerId":"456a80c8","currency":"CAD",
                    "totalCents":239800,"lines":[{"sku":"LAP-001","quantity":2,"unitPriceCents":119900},
                                                 {"sku":"MOU-001","quantity":1,"unitPriceCents":0}]}}""";

    @Test
    void anOrderPlacedBecomesOneNoticeWithTheItemCount() {
        listener.on(new ConsumerRecord<>("orders.events", 0, 0L, "8f3c", PLACED));

        assertThat(notices).singleElement().satisfies(n -> {
            assertThat(n.orderId()).startsWith("8f3c2a10");
            assertThat(n.items()).isEqualTo(3);
            assertThat(n.totalCents()).isEqualTo(239800);
        });
    }

    @Test
    void seededOrdersAndOtherEventTypesSendNothing() {
        var seeded = new ConsumerRecord<>("orders.events", 0, 1L, "8f3c", PLACED);
        seeded.headers().add("seed", "true".getBytes(UTF_8));
        listener.on(seeded);
        listener.on(new ConsumerRecord<>("orders.events", 0, 2L, "8f3c", PLACED.replace("OrderPlaced", "OrderShipped")));

        assertThat(notices).isEmpty();
    }
}