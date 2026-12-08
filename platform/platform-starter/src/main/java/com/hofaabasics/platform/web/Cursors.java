package com.hofaabasics.platform.web;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.StringJoiner;
import java.util.UUID;
import org.springframework.data.domain.KeysetScrollPosition;
import org.springframework.data.domain.ScrollPosition;

/**
 * Encodes a keyset position as base64url text, one "key=type:value" line per sort key.
 * Opaque to clients; never widens access, because tenant and owner filters apply on every page.
 */
public final class Cursors {
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    public static String encode(ScrollPosition position) {
        if (!(position instanceof KeysetScrollPosition keyset)) {
            throw new IllegalArgumentException("Only keyset positions can be encoded");
        }
        StringJoiner lines = new StringJoiner("\n");
        keyset.getKeys().forEach((key, value) -> lines.add(key + "=" + typeOf(value) + ":" + value));
        return ENCODER.encodeToString(lines.toString().getBytes(UTF_8));
    }

    /** No cursor = the first page. */
    public static ScrollPosition decode(String cursor) {
        if (cursor == null || cursor.isBlank()) return ScrollPosition.keyset();
        try {
            Map<String, Object> keys = new LinkedHashMap<>();
            for (String line : new String(DECODER.decode(cursor), UTF_8).split("\n")) {
                int eq = line.indexOf('=');
                int colon = line.indexOf(':', eq + 1);
                if (eq < 1 || colon < 0) throw new InvalidCursor();
                keys.put(line.substring(0, eq), parse(line.substring(eq + 1, colon), line.substring(colon + 1)));
            }
            return ScrollPosition.forward(keys);
        } catch (IllegalArgumentException | DateTimeParseException e) {
            throw new InvalidCursor();   // not base64, a bad UUID, a bad date: always the same clean error
        }
    }

    private static String typeOf(Object value) {
        return switch (value) {
            case String s -> "s";
            case Long l -> "l";
            case Integer i -> "i";
            case UUID u -> "u";
            case Instant t -> "t";
            case LocalDate d -> "d";
            default -> throw new IllegalArgumentException("Unsupported cursor key type: " + value.getClass());
        };
    }

    private static Object parse(String type, String text) {
        return switch (type) {
            case "s" -> text;
            case "l" -> Long.parseLong(text);
            case "i" -> Integer.parseInt(text);
            case "u" -> UUID.fromString(text);
            case "t" -> Instant.parse(text);
            case "d" -> LocalDate.parse(text);
            default -> throw new InvalidCursor();
        };
    }

    private Cursors() {}
}