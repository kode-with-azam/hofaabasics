package com.hofaabasics.platform.validation;

import static java.lang.annotation.ElementType.*;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

/** A phone number in E.164 form: +, country code, number, no spaces (+14165550123). Null is valid. */
@Target({FIELD, METHOD, PARAMETER, RECORD_COMPONENT, TYPE_USE})
@Retention(RUNTIME)
@Constraint(validatedBy = PhoneE164Validator.class)
public @interface PhoneE164 {
    String message() default "{hofaa.validation.phone}";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}