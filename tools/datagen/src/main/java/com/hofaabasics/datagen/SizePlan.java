package com.hofaabasics.datagen;

/** How much data each size means. "huge" (millions of rows, bulk mode) arrives in Step 13.8. */
public record SizePlan(int categories, int products, int customers) {

    public static SizePlan of(String size) {
        return switch (size) {
            case "small" -> new SizePlan(5, 60, 20);          // quick tests
            case "demo"  -> new SizePlan(30, 1_000, 50);      // laptops, CI end-to-end, test environment
            case "large" -> new SizePlan(100, 20_000, 2_000);
            default -> throw new IllegalArgumentException("--size must be small, demo or large, not: " + size);
        };
    }
}