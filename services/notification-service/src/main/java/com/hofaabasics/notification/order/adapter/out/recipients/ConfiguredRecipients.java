package com.hofaabasics.notification.order.adapter.out.recipients;

import com.hofaabasics.notification.order.domain.port.out.Recipients;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Step 6.5b: one local inbox for every customer. Step 11.15 replaces this adapter with the real address lookup. */
@Component
class ConfiguredRecipients implements Recipients {

    private final String inbox;

    ConfiguredRecipients(@Value("${hofaa.notification.demo-recipient}") String inbox) { this.inbox = inbox; }

    @Override
    public String emailFor(String customerId) { return inbox; }
}