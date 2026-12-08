package com.hofaabasics.platform.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.hofaabasics.platform.validation.CanadianPostalCode;
import jakarta.validation.Validation;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.validation.DirectFieldBindingResult;
import org.springframework.validation.beanvalidation.SpringValidatorAdapter;

class FieldErrorsTest {
    record Line(@Positive int quantity, @CanadianPostalCode String postalCode) {}

    @Test void everyInvalidFieldIsListedWithItsConstraintName() {
        var line = new Line(0, "12345");
        var errors = new DirectFieldBindingResult(line, "line");
        new SpringValidatorAdapter(Validation.buildDefaultValidatorFactory().getValidator()).validate(line, errors);

        List<FieldErrors.Item> items = FieldErrors.from(errors);

        assertThat(items).extracting(FieldErrors.Item::field).containsExactlyInAnyOrder("quantity", "postalCode");
        assertThat(items).extracting(FieldErrors.Item::code).containsExactlyInAnyOrder("Positive", "CanadianPostalCode");
    }
}