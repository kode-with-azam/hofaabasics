package com.hofaabasics.insights.audit.domain.port.in;

/** A cursor that this service did not issue, or that was changed on the way. */
public class InvalidAuditCursorException extends IllegalArgumentException {
    public InvalidAuditCursorException() { super("invalid cursor"); }
}