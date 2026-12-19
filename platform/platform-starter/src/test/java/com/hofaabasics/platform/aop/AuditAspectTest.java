package com.hofaabasics.platform.aop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

class AuditAspectTest {
    record ChangePrice(String sku, long cents) {}

    static class RecordingTrail implements AuditTrail {
        final List<String> entries = new ArrayList<>();
        @Override public void record(String action, String resourceType, String resourceId, String outcome) {
            entries.add(action + " " + resourceType + " " + resourceId);
        }
    }

    static class PriceService {
        @AuditedAction(action = "PRICE_CHANGED", resourceType = "price", resourceId = "#cmd.sku()")
        public void change(ChangePrice cmd) {
            if (cmd.cents() < 0) throw new IllegalArgumentException("negative price");
        }

        public void changeFromInside(ChangePrice cmd) { change(cmd); }   // this.change(): no proxy in between
    }

    @Configuration
    @EnableAspectJAutoProxy(proxyTargetClass = true)
    static class Config {
        @Bean RecordingTrail trail() { return new RecordingTrail(); }
        @Bean AuditAspect auditAspect(RecordingTrail trail) { return new AuditAspect(trail, new SpelArguments()); }
        @Bean PriceService priceService() { return new PriceService(); }
    }

    private final AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(Config.class);
    private final PriceService service = ctx.getBean(PriceService.class);
    private final RecordingTrail trail = ctx.getBean(RecordingTrail.class);

    @AfterEach void close() { ctx.close(); }

    @Test void aSuccessfulCallRecordsExactlyOneEntry() {
        service.change(new ChangePrice("LAP-001", 129_900));
        assertThat(trail.entries).containsExactly("PRICE_CHANGED price LAP-001");
    }

    @Test void aFailedCallRecordsNothing() {
        assertThatThrownBy(() -> service.change(new ChangePrice("LAP-001", -1))).isInstanceOf(IllegalArgumentException.class);
        assertThat(trail.entries).isEmpty();
    }

    @Test void aCallFromInsideTheSameClassSkipsTheAspect() {
        service.changeFromInside(new ChangePrice("LAP-001", 129_900));
        assertThat(trail.entries).isEmpty();   // the trap: same for @Transactional
    }
}