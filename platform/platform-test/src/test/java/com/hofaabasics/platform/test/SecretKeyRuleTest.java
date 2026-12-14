package com.hofaabasics.platform.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Pins down which key names count as secrets (Step 4.1b narrowed "token", "api-key", "credential" to the end of the key). */
class SecretKeyRuleTest {

    @TempDir Path dir;

    private List<String> check(String yaml) throws IOException {
        Files.writeString(dir.resolve("application.yml"), yaml);
        return NoSecretsInConfig.violations(dir);
    }

    @Test
    void keysThatOnlyMentionTokensAreNotSecrets() throws IOException {
        assertThat(check("""
            spring.cloud.gateway.server.webflux.default-filters:
              - name: RequestRateLimiter
                args:
                  redis-rate-limiter.requestedTokens: 1
            spring.security.oauth2.client.provider.kc.token-uri: http://localhost:8180/realms/x/protocol/openid-connect/token
            """)).isEmpty();
    }

    @Test
    void keysEndingInTokenApiKeyOrCredentialsAreStillCaught() throws IOException {
        var problems = check("""
            hofaa.github.access-token: not-a-real-value
            hofaa.maps.api-key: not-a-real-value
            hofaa.partner.apikey: not-a-real-value
            hofaa.ftp.credentials: not-a-real-value
            """);

        assertThat(problems).hasSize(4)
            .noneMatch(p -> p.contains("not-a-real-value"));   // messages name the key, never the value
    }

    @Test
    void secretWordsAnywhereInTheKeyAreStillCaught() throws IOException {
        assertThat(check("""
            hofaa.aws.secret-key: not-a-real-value
            spring.kafka.properties.sasl.jaas.config: not-a-real-value
            """)).hasSize(2);
    }

    @Test
    void aPlaceholderWithoutDefaultPasses() throws IOException {
        assertThat(check("""
            hofaa.github.access-token: ${GITHUB_TOKEN}
            """)).isEmpty();
    }
}