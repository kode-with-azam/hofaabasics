package com.hofaabasics.notification;          // notification-service; use each service's own base package

import static org.assertj.core.api.Assertions.assertThat;

import com.hofaabasics.platform.test.NoSecretsInConfig;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class NoSecretsInConfigTest {
    @Test
    void everySecretInConfigIsAnExternalReference() throws Exception {
        assertThat(NoSecretsInConfig.violations(Path.of("src/main/resources")))   // Maven runs tests from the module folder
                .as("put the value in .env and reference it as ${NAME}")
                .isEmpty();
    }
}