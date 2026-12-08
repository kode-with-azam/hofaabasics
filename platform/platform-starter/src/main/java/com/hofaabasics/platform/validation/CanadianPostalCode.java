package com.hofaabasics.platform.validation;

import static java.lang.annotation.ElementType.*;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

/** A Canadian postal code such as K1A 0B1. Null is valid: add @NotBlank when the field is required. */
@Target({FIELD, METHOD, PARAMETER, RECORD_COMPONENT, TYPE_USE})
@Retention(RUNTIME)
@Constraint(validatedBy = CanadianPostalCodeValidator.class)
public @interface CanadianPostalCode {
    String message() default "{hofaa.validation.postalCode}";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}