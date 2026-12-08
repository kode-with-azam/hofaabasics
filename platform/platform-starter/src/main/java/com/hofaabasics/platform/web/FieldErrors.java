package com.hofaabasics.platform.web;

import java.util.List;
import java.util.stream.Stream;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.validation.Errors;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

/** One entry per invalid field: { "field": "lines[0].quantity", "code": "Positive", "message": "must be greater than 0" }. */
public final class FieldErrors {

    public record Item(String field, String code, String message) {}

    /** From a @Valid request body. */
    public static List<Item> from(Errors errors) {
        Stream<Item> fields = errors.getFieldErrors().stream()
                .map(e -> new Item(e.getField(), e.getCode(), e.getDefaultMessage()));
        Stream<Item> global = errors.getGlobalErrors().stream()   // class-level rules, e.g. "from must be before to"
                .map(e -> new Item("", e.getCode(), e.getDefaultMessage()));
        return Stream.concat(fields, global).toList();
    }

    /** From @Validated path variables and query parameters (?size=, ?after=). */
    public static List<Item> from(HandlerMethodValidationException ex) {
        return ex.getParameterValidationResults().stream()
                .flatMap(r -> r.getResolvableErrors().stream()
                        .map(e -> new Item(r.getMethodParameter().getParameterName(), lastCode(e), e.getDefaultMessage())))
                .toList();
    }

    private static String lastCode(MessageSourceResolvable e) {
        String[] codes = e.getCodes();
        return codes == null || codes.length == 0 ? "Invalid" : codes[codes.length - 1];
    }

    private FieldErrors() {}
}