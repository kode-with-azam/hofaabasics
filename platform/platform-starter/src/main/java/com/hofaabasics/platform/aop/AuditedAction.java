package com.hofaabasics.platform.aop;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Records an audit entry after the method succeeds. Named so it never clashes with Hibernate Envers' @Audited. */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AuditedAction {
    String action();          // e.g. PRICE_CHANGED
    String resourceType();    // e.g. price
    String resourceId();      // a SpEL expression over the arguments, e.g. "#cmd.sku()"; #result is the return value
}