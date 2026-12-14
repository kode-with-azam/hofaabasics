package com.hofaabasics.platform.crypto;

import java.security.GeneralSecurityException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;

/** A SecretBox bean only in services that store such secrets: they set hofaa.crypto.keyset: ${HOFAA_TINK_KEYSET}. */
@AutoConfiguration
@ConditionalOnProperty("hofaa.crypto.keyset")
public class PlatformCryptoAutoConfiguration {
    @Bean
    SecretBox secretBox(@Value("${hofaa.crypto.keyset}") String keyset) throws GeneralSecurityException {
        return SecretBox.fromBase64Json(keyset);
    }
}