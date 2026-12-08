package com.hofaabasics.platform.error;

import java.util.Map;

/**
 * Base class for business failures. Subclasses live in each service's domain, e.g.
 * new OutOfStock(sku, available) -> code OUT_OF_STOCK, kind CONFLICT, details {sku, available}.
 */
public abstract class DomainException extends RuntimeException {
    private final String code;
    private final ErrorKind kind;
    private final Map<String, Object> details;

    protected DomainException(String code, ErrorKind kind, String message, Map<String, Object> details) {
        super(message);
        this.code = code;
        this.kind = kind;
        this.details = Map.copyOf(details);
    }

    public String code() { return code; }
    public ErrorKind kind() { return kind; }
    public Map<String, Object> details() { return details; }
}