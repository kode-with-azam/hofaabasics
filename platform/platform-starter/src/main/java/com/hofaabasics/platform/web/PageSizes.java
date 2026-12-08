package com.hofaabasics.platform.web;

/** Every list endpoint: size defaults to 20, is capped at 100; a bigger request gets 100, not an error. */
public final class PageSizes {
    public static final int DEFAULT = 20;
    public static final int MAX = 100;

    public static int clamp(Integer requested) {
        if (requested == null || requested < 1) return DEFAULT;
        return Math.min(requested, MAX);
    }

    private PageSizes() {}
}