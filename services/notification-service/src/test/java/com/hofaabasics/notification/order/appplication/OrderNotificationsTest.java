package com.hofaabasics.notification.order.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.hofaabasics.notification.order.domain.port.in.NotifyOrderPlacedUseCase.OrderPlacedNotice;
import com.hofaabasics.notification.order.domain.port.out.Mailer;
import com.hofaabasics.notification.order.domain.port.out.SeenEvents;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OrderNotificationsTest {

    private final Set<UUID> seenIds = new HashSet<>();
    private final SeenEvents seen = new SeenEvents() {
        @Override public boolean firstTime(UUID id) { return seenIds.add(id); }
        @Override public void forget(UUID id) { seenIds.remove(id); }
    };
    private final List<String> sent = new ArrayList<>();
    private final Mailer mailer = (to, subject, body) -> sent.add(to + " | " + subject + " | " + body);

    private final OrderNotice notice = new OrderNotice();

    @Test
    void theSameEventTwiceSendsOneEmail() {
        var service = new OrderNotifications(seen, customer -> "customer@hofaa.local", mailer);

        assertThat(service.orderPlaced(notice.event)).isTrue();
        assertThat(service.orderPlaced(notice.event)).isFalse();             // a redelivery

        assertThat(sent).hasSize(1);
        assertThat(sent.getFirst()).contains("customer@hofaa.local", "Your order 8f3c2a10 is placed", "3 item(s)", "CAD 2398.00");
    }

    @Test
    void aFailedSendIsForgottenSoTheRetrySendsIt() {
        int[] calls = {0};
        Mailer flaky = (to, subject, body) -> {
            if (calls[0]++ == 0) throw new IllegalStateException("SMTP down");
            sent.add(subject);
        };
        var service = new OrderNotifications(seen, customer -> "customer@hofaa.local", flaky);

        assertThatThrownBy(() -> service.orderPlaced(notice.event)).hasMessage("SMTP down");
        assertThat(service.orderPlaced(notice.event)).isTrue();              // the platform's retry

        assertThat(sent).hasSize(1);
    }

    private static final class OrderNotice {
        final OrderPlacedNotice event = new OrderPlacedNotice(UUID.randomUUID(),
                "8f3c2a10-1111-4b7d-9a3f-2d8e5b6c7a10", "customer-1", "CAD", 239800, 3);
    }
}