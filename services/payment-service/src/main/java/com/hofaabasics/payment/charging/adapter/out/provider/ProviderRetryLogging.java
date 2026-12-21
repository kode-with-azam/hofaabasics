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
}