package com.hofaabasics.platform.web;

import java.util.List;
import org.springframework.data.domain.Page;

/** { "items": [...], "page": { "number": 2, "size": 20, "totalElements": 245, "totalPages": 13 } } */
public record OffsetPage<T>(List<T> items, Info page) {

    public record Info(int number, int size, long totalElements, int totalPages) {}

    public static <T> OffsetPage<T> of(Page<T> page) {
        return new OffsetPage<>(List.copyOf(page.getContent()),
                new Info(page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages()));
    }
}