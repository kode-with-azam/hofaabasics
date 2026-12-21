package com.hofaabasics.platform.resilience;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.core.registry.EntryAddedEvent;
import io.github.resilience4j.core.registry.EntryRemovedEvent;
import io.github.resilience4j.core.registry.EntryReplacedEvent;
import io.github.resilience4j.core.registry.RegistryEventConsumer;
import io.github.resilience4j.retry.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;

/**
 * Step 7.8a: every retry, every circuit change, and why a circuit opened, leaves a WARN line, in every service that
 * uses Resilience4j. The class names are strings, so a service without Resilience4j never loads this class.
 */
@AutoConfiguration
@ConditionalOnClass(name = {"io.github.resilience4j.circuitbreaker.CircuitBreaker", "io.github.resilience4j.retry.Retry"})
public class ResilienceLoggingAutoConfiguration {

    private static final Logger log = LoggerFactory.getLogger(ResilienceLoggingAutoConfiguration.class);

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