package com.hofaabasics.order.ordering.domain.port.out;

import com.hofaabasics.order.ordering.domain.DomainEvent;

public interface EventPublisher {
    void publish(DomainEvent event);
}