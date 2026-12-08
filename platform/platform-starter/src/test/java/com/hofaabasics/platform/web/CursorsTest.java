package com.hofaabasics.platform.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.KeysetScrollPosition;
import org.springframework.data.domain.ScrollPosition;

class CursorsTest {

    @Test void roundTripKeepsKeysAndTheirTypes() {
        Map<String, Object> keys = new LinkedHashMap<>();
        keys.put("placedAt", Instant.parse("2026-12-03T22:10:04Z"));
        keys.put("id", UUID.fromString("8f3c2b1a-0000-4000-8000-000000000001"));

        String cursor = Cursors.encode(ScrollPosition.forward(keys));
        var decoded = (KeysetScrollPosition) Cursors.decode(cursor);

        assertThat(decoded.getKeys()).containsExactlyEntriesOf(keys);   // an Instant comes back as an Instant
        assertThat(cursor).doesNotContain("+", "/", "=");                 // URL-safe, no padding
    }

    @Test void noCursorMeansTheFirstPage() {
        assertThat(((KeysetScrollPosition) Cursors.decode(null)).isInitial()).isTrue();
        assertThat(((KeysetScrollPosition) Cursors.decode("")).isInitial()).isTrue();
    }

    @Test void garbageIsAnInvalidCursor() {
        assertThatThrownBy(() -> Cursors.decode("not base64!")).isInstanceOf(InvalidCursor.class);
    }

    @Test void aTamperedValueIsAnInvalidCursor() {
        String tampered = java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString("id=u:not-a-uuid".getBytes());
        assertThatThrownBy(() -> Cursors.decode(tampered)).isInstanceOf(InvalidCursor.class);
    }
}