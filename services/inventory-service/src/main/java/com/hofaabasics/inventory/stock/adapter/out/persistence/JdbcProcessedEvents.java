package com.hofaabasics.inventory.stock.adapter.out.persistence;

import com.hofaabasics.inventory.stock.domain.port.out.ProcessedEvents;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(propagation = Propagation.MANDATORY)    // the mark and the work commit together, or neither does
class JdbcProcessedEvents implements ProcessedEvents {

    private final JdbcClient jdbc;

    JdbcProcessedEvents(JdbcClient jdbc) { this.jdbc = jdbc; }

    @Override
    public boolean firstTime(String consumer, UUID eventId) {
        return jdbc.sql("INSERT INTO inventory.processed_event (consumer, event_id) VALUES (:c, :e) ON CONFLICT DO NOTHING")
                .param("c", consumer).param("e", eventId)
                .update() == 1;
    }
}