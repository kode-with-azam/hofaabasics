package com.hofaabasics.platform.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.regex.Pattern;

public class CanadianPostalCodeValidator implements ConstraintValidator<CanadianPostalCode, String> {
    // Canada Post never uses D, F, I, O, Q, U, and never W or Z as the first letter
    private static final Pattern POSTAL = Pattern.compile("[ABCEGHJ-NPRSTVXY]\\d[ABCEGHJ-NPRSTV-Z] \\d[ABCEGHJ-NPRSTV-Z]\\d");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null || POSTAL.matcher(Normalize.postalCode(value)).matches();
    }
}