package com.hofaabasics.notification.order.domain.port.out;

public interface Recipients {
    String emailFor(String customerId);
}