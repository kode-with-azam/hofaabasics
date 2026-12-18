package com.hofaabasics.insights.audit.application;

import com.hofaabasics.insights.audit.domain.AuditEntry;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Component;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

/** sha256(previous hash + canonical entry). Canonical = sorted keys at every level, so the same entry always gives the same text. */
@Component
class AuditHasher {

    private final JsonMapper canonical = JsonMapper.builder()
            .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)       // nested "details" keys sorted too
            .build();

    String hash(String prevHash, long seq, AuditEntry e) {
        Map<String, Object> fields = new TreeMap<>();                     // top-level keys sorted
        fields.put("seq", seq);
        fields.put("id", e.id().toString());
        fields.put("tenantId", e.tenantId());
        fields.put("occurredAt", e.occurredAt().toString());
        fields.put("actorId", e.actorId());
        fields.put("actorType", e.actorType());
        fields.put("action", e.action());
        fields.put("resourceType", e.resourceType());
        fields.put("resourceId", e.resourceId());
        fields.put("outcome", e.outcome());
        fields.put("sourceService", e.sourceService());
        fields.put("correlationId", e.correlationId());
        fields.put("details", e.details());
        String text = (prevHash == null ? "" : prevHash) + canonical.writeValueAsString(fields);
        return sha256(text);
    }

    private static String sha256(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is always available", e);
        }
    }
}