package com.hofaabasics.order.ordering.adapter.out.events;

import com.hofaabasics.order.ordering.domain.DomainEvent;
import com.hofaabasics.order.ordering.domain.port.out.EventPublisher;
import com.hofaabasics.platform.outbox.Outbox;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Step 6.4: an event is a row in the same transaction as the change. The platform's relay sends it (Steps 6.5, 6.11c). */
@Component
class OutboxEventPublisher implements EventPublisher {

    private final Outbox outbox;
    private final OrderEvents events;

    OutboxEventPublisher(Outbox outbox, OrderEvents events) {
        this.outbox = outbox;
        this.events = events;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)   // refuse to run outside the caller's transaction
    public void publish(DomainEvent event) {
        var envelope = events.toEnvelope(event);
        outbox.add(envelope.eventId(), OrderEvents.TOPIC, envelope.aggregateId(), envelope.eventType(), envelope);
    }
}