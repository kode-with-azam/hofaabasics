package com.hofaabasics.notification.order.application;

import com.hofaabasics.notification.order.domain.port.in.NotifyOrderPlacedUseCase;
import com.hofaabasics.notification.order.domain.port.out.Mailer;
import com.hofaabasics.notification.order.domain.port.out.Recipients;
import com.hofaabasics.notification.order.domain.port.out.SeenEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
class OrderNotifications implements NotifyOrderPlacedUseCase {

    private static final Logger log = LoggerFactory.getLogger(OrderNotifications.class);

    private final SeenEvents seen;
    private final Recipients recipients;
    private final Mailer mailer;

    OrderNotifications(SeenEvents seen, Recipients recipients, Mailer mailer) {
        this.seen = seen;
        this.recipients = recipients;
        this.mailer = mailer;
    }

    @Override
    public boolean orderPlaced(OrderPlacedNotice notice) {
        if (!seen.firstTime(notice.eventId())) {
            log.info("Duplicate OrderPlaced {} for order {} ignored", notice.eventId(), notice.orderId());
            return false;
        }
        try {
            mailer.send(recipients.emailFor(notice.customerId()),
                    "Your order " + shortId(notice.orderId()) + " is placed", body(notice));
            log.info("Order {} confirmation sent", notice.orderId());
            return true;
        } catch (RuntimeException e) {
            seen.forget(notice.eventId());           // not sent: the retry or a DLQ replay may try again
            throw e;
        }
    }

    private static String body(OrderPlacedNotice n) {
        return """
                Thank you for your order %s.

                %d item(s), total %s %s.

                We will email you again when it ships.
                """.formatted(shortId(n.orderId()), n.items(), n.currency(), money(n.totalCents()));
    }

    private static String shortId(String orderId) { return orderId.length() > 8 ? orderId.substring(0, 8) : orderId; }

    private static String money(long cents) { return "%d.%02d".formatted(cents / 100, cents % 100); }
}