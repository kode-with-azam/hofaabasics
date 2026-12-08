package com.hofaabasics.platform.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.regex.Pattern;

/** Format check only. Step 11.15 (SMS) adds Google's libphonenumber to turn "416 555-0123" into +14165550123. */
public class PhoneE164Validator implements ConstraintValidator<PhoneE164, String> {
    private static final Pattern E164 = Pattern.compile("\\+[1-9]\\d{7,14}");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null || E164.matcher(value).matches();
    }
}