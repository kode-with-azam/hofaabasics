package com.hofaabasics.payment.charging.adapter.out.provider;

import io.github.resilience4j.core.registry.EntryAddedEvent;
import io.github.resilience4j.core.registry.EntryRemovedEvent;
import io.github.resilience4j.core.registry.EntryReplacedEvent;
import io.github.resilience4j.core.registry.RegistryEventConsumer;
import io.github.resilience4j.retry.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;

/** Step 7.3: every inner retry leaves a WARN line, so a struggling provider is visible before anything reaches the DLQ. */
@Configuration
class ProviderRetryLogging {

    private static final Logger log = LoggerFactory.getLogger(ProviderRetryLogging.class);

    @Bean
    RegistryEventConsumer<Retry> retryLogging() {
        return new RegistryEventConsumer<>() {
            @Override
            public void onEntryAddedEvent(EntryAddedEvent<Retry> added) {
                added.getAddedEntry().getEventPublisher().onRetry(e -> log.warn("Retry {}: attempt {} failed, next try in {} ms: {}",
                e.getName(), e.getNumberOfRetryAttempts(), e.getWaitInterval().toMillis(), String.valueOf(e.getLastThrowable())));
            }
            @Override public void onEntryRemovedEvent(EntryRemovedEvent<Retry> removed) { }
            @Override public void onEntryReplacedEvent(EntryReplacedEvent<Retry> replaced) { }
        };
    }

    @Bean
    RegistryEventConsumer<CircuitBreaker> circuitLogging() {              // Step 7.4: CLOSED -> OPEN -> HALF_OPEN -> CLOSED, each logged
        return new RegistryEventConsumer<>() {
            @Override
            public void onEntryAddedEvent(EntryAddedEvent<CircuitBreaker> added) {
                var events = added.getAddedEntry().getEventPublisher();
                events.onStateTransition(e -> log.warn("Circuit {}: {}", e.getCircuitBreakerName(), e.getStateTransition()));
                events.onFailureRateExceeded(e -> log.warn("Circuit {}: failure rate {}% is over the threshold",       // why it opens
                        e.getCircuitBreakerName(), e.getFailureRate()));
                events.onSlowCallRateExceeded(e -> log.warn("Circuit {}: slow-call rate {}% is over the threshold",
                        e.getCircuitBreakerName(), e.getSlowCallRate()));
            }
            @Override public void onEntryRemovedEvent(EntryRemovedEvent<CircuitBreaker> removed) { }
            @Override public void onEntryReplacedEvent(EntryReplacedEvent<CircuitBreaker> replaced) { }
        };
    }
}