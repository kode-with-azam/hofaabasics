package com.hofaabasics.notification.order.domain.port.out;

public interface Mailer {
    void send(String to, String subject, String body);
}