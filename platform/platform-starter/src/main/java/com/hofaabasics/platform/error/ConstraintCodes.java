package com.hofaabasics.platform.error;

import java.util.Map;

/** A module's own constraint names and the error codes they mean, e.g. "ux_price_live" -> "SKU_EXISTS". */
@FunctionalInterface
public interface ConstraintCodes {
    Map<String, String> codes();
}