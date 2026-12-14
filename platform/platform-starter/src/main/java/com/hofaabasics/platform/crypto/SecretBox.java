package com.hofaabasics.platform.crypto;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.google.crypto.tink.Aead;
import com.google.crypto.tink.InsecureSecretKeyAccess;
import com.google.crypto.tink.KeysetHandle;
import com.google.crypto.tink.RegistryConfiguration;
import com.google.crypto.tink.TinkJsonProtoKeysetFormat;
import com.google.crypto.tink.aead.AeadConfig;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Step 3.5: authenticated encryption (AES-256-GCM via Tink) for secrets we must use again, such as a shop's carrier key.
 * Each ciphertext is bound to a context (tenant|table|column): copied into another row, it no longer decrypts.
 */
public final class SecretBox {

    private final Aead aead;

    public SecretBox(KeysetHandle keyset) throws GeneralSecurityException {
        AeadConfig.register();                                                     // tells Tink which algorithms exist
        this.aead = keyset.getPrimitive(RegistryConfiguration.get(), Aead.class);
    }

    /**
     * Locally the keyset is plain JSON, base64-encoded in HOFAA_TINK_KEYSET (made by gen-local-secrets.sh with tinkey).
     * "Insecure" in the API name means "the key is not wrapped by a KMS"; on AWS it is (Phase 31), and this method is replaced.
     */
    public static SecretBox fromBase64Json(String base64Keyset) throws GeneralSecurityException {
        String json = new String(Base64.getMimeDecoder().decode(base64Keyset.strip()), UTF_8);   // MIME decoder ignores line breaks
        return new SecretBox(TinkJsonProtoKeysetFormat.parseKeyset(json, RegistryConfiguration.get(), InsecureSecretKeyAccess.get()));
    }

    /** The context binds a ciphertext to its place. It is not secret and is not stored. */
    public static String context(String tenantId, String table, String column) {
        return tenantId + "|" + table + "|" + column;
    }

    public String seal(String plain, String context) throws GeneralSecurityException {
        return Base64.getEncoder().encodeToString(aead.encrypt(plain.getBytes(UTF_8), context.getBytes(UTF_8)));
    }

    /** Throws GeneralSecurityException if the ciphertext was changed, or the context is not the one it was sealed with. */
    public String open(String sealed, String context) throws GeneralSecurityException {
        return new String(aead.decrypt(Base64.getDecoder().decode(sealed), context.getBytes(UTF_8)), UTF_8);
    }

    /** For high-entropy keys WE generate (32 random bytes): a fast hash is enough. Never for passwords people choose. */
    public static String hashApiKey(String key) throws NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(key.getBytes(UTF_8)));
    }
}