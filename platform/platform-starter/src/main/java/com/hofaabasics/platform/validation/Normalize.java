package com.hofaabasics.platform.validation;

import java.util.Locale;

/** Normalize first, then validate (Step 1.10). */
public final class Normalize {

    /** "k1a0b1", " K1A-0B1 " -> "K1A 0B1"; anything else is returned upper-cased and trimmed for the validator to judge. */
    public static String postalCode(String raw) {
        if (raw == null) return null;
        String compact = raw.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
        return compact.length() == 6 ? compact.substring(0, 3) + " " + compact.substring(3) : raw.trim().toUpperCase(Locale.ROOT);
    }

    public static String email(String raw) {
        return raw == null ? null : raw.trim().toLowerCase(Locale.ROOT);
    }

    private Normalize() {}
}