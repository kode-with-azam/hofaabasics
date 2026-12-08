package com.hofaabasics.platform.web;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.ScrollPosition;
import org.springframework.data.domain.Window;

/** { "items": [...], "page": { "size": 20, "nextCursor": "…", "hasMore": true } } */
public record CursorPage<T>(List<T> items, Info page) {

    public record Info(int size, String nextCursor, boolean hasMore) {}

    /** No total count on purpose: counting millions of rows is a query of its own. */
    public static <T> CursorPage<T> of(Window<T> window, Function<ScrollPosition, String> encoder) {
        List<T> items = window.getContent();
        boolean more = window.hasNext() && !items.isEmpty();
        String next = more ? encoder.apply(window.positionAt(items.size() - 1)) : null;
        return new CursorPage<>(List.copyOf(items), new Info(items.size(), next, more));
    }
}