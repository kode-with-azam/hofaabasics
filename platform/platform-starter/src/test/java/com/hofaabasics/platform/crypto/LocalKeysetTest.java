package com.hofaabasics.platform.crypto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import org.junit.jupiter.api.Test;

/** Proves the keyset that gen-local-secrets.sh put in .env is valid. Skipped when .env is not loaded (for example in CI). */
class LocalKeysetTest {
    @Test
    void theKeysetFromEnvWorks() throws Exception {
        String keyset = System.getenv("HOFAA_TINK_KEYSET");
        assumeTrue(keyset != null && !keyset.isBlank(), "HOFAA_TINK_KEYSET not set: run with .env loaded");

        var box = SecretBox.fromBase64Json(keyset);
        String context = SecretBox.context("hofaa", "check", "value");
        assertThat(box.open(box.seal("round trip", context), context)).isEqualTo("round trip");
    }
}