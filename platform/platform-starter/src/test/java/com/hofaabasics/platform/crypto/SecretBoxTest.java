package com.hofaabasics.platform.crypto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.google.crypto.tink.KeysetHandle;
import com.google.crypto.tink.aead.AeadConfig;
import com.google.crypto.tink.aead.PredefinedAeadParameters;
import java.security.GeneralSecurityException;
import java.util.Base64;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SecretBoxTest {

    private static final String SHOP_A = SecretBox.context("shop-a", "partner_account", "api_key");
    private static final String SHOP_B = SecretBox.context("shop-b", "partner_account", "api_key");

    @BeforeAll
    static void registerTink() throws GeneralSecurityException { AeadConfig.register(); }

    private static KeysetHandle newKeyset() throws GeneralSecurityException {
        return KeysetHandle.newBuilder()
                .addEntry(KeysetHandle.generateEntryFromParameters(PredefinedAeadParameters.AES256_GCM)
                        .withRandomId().makePrimary())                    // one fresh key, marked as the one to encrypt with
                .build();
    }

    @Test
    void sealedValuesOpenAgain() throws Exception {
        var box = new SecretBox(newKeyset());
        String sealed = box.seal("carrier-key-123", SHOP_A);

        assertThat(sealed).doesNotContain("carrier-key-123");                      // the stored text reveals nothing
        assertThat(box.open(sealed, SHOP_A)).isEqualTo("carrier-key-123");
    }

    @Test
    void sealingTheSameValueTwiceGivesDifferentCiphertext() throws Exception {
        var box = new SecretBox(newKeyset());
        assertThat(box.seal("same", SHOP_A)).isNotEqualTo(box.seal("same", SHOP_A));   // a random nonce each time
    }

    @Test
    void aValueCopiedIntoAnotherShopsRowDoesNotOpen() throws Exception {
        var box = new SecretBox(newKeyset());
        String sealed = box.seal("carrier-key-123", SHOP_A);

        assertThatThrownBy(() -> box.open(sealed, SHOP_B)).isInstanceOf(GeneralSecurityException.class);
    }

    @Test
    void aTamperedCiphertextDoesNotOpen() throws Exception {
        var box = new SecretBox(newKeyset());
        byte[] bytes = Base64.getDecoder().decode(box.seal("carrier-key-123", SHOP_A));
        bytes[bytes.length - 1] ^= 1;                                               // flip one bit
        String tampered = Base64.getEncoder().encodeToString(bytes);

        assertThatThrownBy(() -> box.open(tampered, SHOP_A)).isInstanceOf(GeneralSecurityException.class);
    }

    @Test
    void afterRotationOldValuesStillOpenAndNewOnesUseTheNewKey() throws Exception {
        var oldKeyset = newKeyset();
        String sealedBefore = new SecretBox(oldKeyset).seal("carrier-key-123", SHOP_A);

        var rotated = KeysetHandle.newBuilder(oldKeyset)                          // keep the old key ...
                .addEntry(KeysetHandle.generateEntryFromParameters(PredefinedAeadParameters.AES256_GCM)
                        .withRandomId().makePrimary())                              // ... add a new one and make it primary
                .build();
        var box = new SecretBox(rotated);

        assertThat(box.open(sealedBefore, SHOP_A)).isEqualTo("carrier-key-123");   // old ciphertext: still readable
        String sealedAfter = box.seal("new", SHOP_A);
        assertThatThrownBy(() -> new SecretBox(oldKeyset).open(sealedAfter, SHOP_A))
                .as("the old keyset alone cannot read a value sealed after rotation")
                .isInstanceOf(GeneralSecurityException.class);
    }

    @Test
    void apiKeyHashesAreStableAndHex() throws Exception {
        assertThat(SecretBox.hashApiKey("hk_live_abc")).hasSize(64).isEqualTo(SecretBox.hashApiKey("hk_live_abc"));
    }
}