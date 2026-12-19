package com.hofaabasics.insights.audit.application;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.hofaabasics.insights.audit.domain.port.in.InvalidAuditCursorException;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

/** Where a page ended: the last entry's time and id. URL-safe text, opaque to callers. */
record AuditCursor(Instant occurredAt, UUID id) {

    String encode() {
        return Base64.getUrlEncoder().withoutPadding().encodeToString((occurredAt + "|" + id).getBytes(UTF_8));
    }

    static AuditCursor decode(String text) {
        try {
            String[] parts = new String(Base64.getUrlDecoder().decode(text), UTF_8).split("\\|", 2);
            return new AuditCursor(Instant.parse(parts[0]), UUID.fromString(parts[1]));
        } catch (RuntimeException e) {
            throw new InvalidAuditCursorException();
        }
    }
}