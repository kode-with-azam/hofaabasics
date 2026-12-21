package com.hofaabasics.platform.resilience;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.resilience4j.core.registry.RegistryEventConsumer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class ResilienceLoggingAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ResilienceLoggingAutoConfiguration.class));

    @Test
    void registersALoggerForRetriesAndOneForCircuits() {
        runner.run(context -> assertThat(context.getBeansOfType(RegistryEventConsumer.class)).hasSize(2));
    }
}