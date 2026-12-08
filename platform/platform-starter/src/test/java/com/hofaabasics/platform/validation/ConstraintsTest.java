package com.hofaabasics.platform.validation;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Locale;
import java.util.Set;
import org.hibernate.validator.HibernateValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ConstraintsTest {
    record Contact(@CanadianPostalCode String postalCode, @PhoneE164 String phone) {}

    static Validator validatorIn(Locale locale) {
        return Validation.byProvider(HibernateValidator.class).configure()
                .defaultLocale(locale).buildValidatorFactory().getValidator();
    }

    private final Validator english = validatorIn(Locale.CANADA);
    private final Validator french = validatorIn(Locale.CANADA_FRENCH);

    @ParameterizedTest
    @ValueSource(strings = {"K1A 0B1", "k1a0b1", "M5V 3L9", " h2y-1c6 "})
    void acceptsCanadianPostalCodes(String code) {
        assertThat(english.validate(new Contact(code, null))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"12345", "K1A 0B", "D1A 0B1", "W1A 0B1", "K1A 0B1X"})
    void rejectsOtherPostalCodes(String code) {
        assertThat(english.validate(new Contact(code, null))).hasSize(1);
    }

    @Test void phoneMustBeE164() {
        assertThat(english.validate(new Contact(null, "+14165550123"))).isEmpty();
        assertThat(english.validate(new Contact(null, "416-555-0123"))).hasSize(1);
        assertThat(english.validate(new Contact(null, "+0123456789"))).hasSize(1);
    }

    @Test void nullIsLeftToNotBlank() {
        assertThat(english.validate(new Contact(null, null))).isEmpty();
    }

    @Test void messagesComeInEnglishAndFrench() {
        Set<ConstraintViolation<Contact>> en = english.validate(new Contact("12345", null));
        Set<ConstraintViolation<Contact>> fr = french.validate(new Contact("12345", null));
        assertThat(en.iterator().next().getMessage()).isEqualTo("must look like A1A 1A1");
        assertThat(fr.iterator().next().getMessage()).isEqualTo("doit ressembler à A1A 1A1");
    }

    @Test void normalizeFormatsPostalCodesAndEmails() {
        assertThat(Normalize.postalCode(" k1a-0b1 ")).isEqualTo("K1A 0B1");
        assertThat(Normalize.email("  Alice@Example.COM ")).isEqualTo("alice@example.com");
    }
}