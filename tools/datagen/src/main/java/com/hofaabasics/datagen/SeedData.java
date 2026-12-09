package com.hofaabasics.datagen;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.SortedMap;

public record SeedData(long seed, String tenant,
                       List<Category> categories, List<Product> products, List<Customer> customers) {

    public record Category(String code, String name) {}

    public record Product(String sku, String name, String categoryCode, String description,
                          SortedMap<String, String> attributes,       // sorted, so toString() is the same on every run
                          long listCents, int stock, int reorderPoint, boolean hasImage, boolean deleted) {}

    public record Customer(String username, String firstName, String lastName, String email, String language,
                           String province, String city, String postalCode, Role role) {}

    /** heavy-buyer gets 300 orders (pagination), never-orders gets none: both arrive with checkout in Phase 8. */
    public enum Role { REGULAR, HEAVY_BUYER, NEVER_ORDERS }

    /** Short SHA-256 of everything generated: same seed and size give the same fingerprint on every machine. */
    public String fingerprint() {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash).substring(0, 12);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}