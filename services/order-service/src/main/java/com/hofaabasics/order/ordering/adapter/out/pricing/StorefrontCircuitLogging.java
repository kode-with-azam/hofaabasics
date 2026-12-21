package com.hofaabasics.order.ordering.adapter.out.pricing;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.core.registry.EntryAddedEvent;
import io.github.resilience4j.core.registry.EntryRemovedEvent;
import io.github.resilience4j.core.registry.EntryReplacedEvent;
import io.github.resilience4j.core.registry.RegistryEventConsumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Step 7.7b: every circuit change, and why it opened, leaves a WARN line. (Same as payment's; both move into the platform in 7.8.) */
@Configuration
class StorefrontCircuitLogging {

    private static final Logger log = LoggerFactory.getLogger(StorefrontCircuitLogging.class);

    @Bean
    RegistryEventConsumer<CircuitBreaker> circuitLogging() {
        return new RegistryEventConsumer<>() {
            @Override
            public void onEntryAddedEvent(EntryAddedEvent<CircuitBreaker> added) {
                var events = added.getAddedEntry().getEventPublisher();
                events.onStateTransition(e -> log.warn("Circuit {}: {}", e.getCircuitBreakerName(), e.getStateTransition()));
                events.onFailureRateExceeded(e -> log.warn("Circuit {}: failure rate {}% is over the threshold",
                        e.getCircuitBreakerName(), e.getFailureRate()));
                events.onSlowCallRateExceeded(e -> log.warn("Circuit {}: slow-call rate {}% is over the threshold",
                        e.getCircuitBreakerName(), e.getSlowCallRate()));
            }
            @Override public void onEntryRemovedEvent(EntryRemovedEvent<CircuitBreaker> removed) { }
            @Override public void onEntryReplacedEvent(EntryReplacedEvent<CircuitBreaker> replaced) { }
        };
    }
}