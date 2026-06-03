package com.gridynamics.forge.guardrail.chain;

import com.gridynamics.forge.guardrail.GuardrailContext;
import com.gridynamics.forge.guardrail.config.GuardrailProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PiiSanitizingValidatorTest {

    private PiiSanitizingValidator validator;
    private final GuardrailContext ctx = GuardrailContext.of("TEST", "T4");

    @BeforeEach
    void setUp() {
        validator = new PiiSanitizingValidator(new GuardrailProperties());
    }

    @Test
    void cleanText() {
        assertThat(validator.validate("Generate JD for backend engineer", ctx)).isEmpty();
    }

    @Test
    void stripsEmail() {
        var s = validator.sanitise("Contact john.doe@gridynamics.com for details");
        assertThat(s).contains("[EMAIL_REDACTED]").doesNotContain("john.doe@gridynamics.com");
    }

    @Test
    void stripsPhone() {
        var s = validator.sanitise("Call +91 9876543210");
        assertThat(s).contains("[PHONE_REDACTED]").doesNotContain("9876543210");
    }

    @Test
    void stripsAadhaar() {
        assertThat(validator.sanitise("Aadhaar: 2345 6789 0123")).contains("[AADHAAR_REDACTED]");
    }

    @Test
    void stripsPan() {
        var s = validator.sanitise("PAN: ABCDE1234F");
        assertThat(s).contains("[PAN_REDACTED]").doesNotContain("ABCDE1234F");
    }

    @Test
    void stripsCreditCard() {
        assertThat(validator.sanitise("Card: 4111111111111111")).contains("[CARD_REDACTED]");
    }

    @Test
    void stripsSSN() {
        assertThat(validator.sanitise("SSN: 123-45-6789")).contains("[SSN_REDACTED]");
    }

    @Test
    void stripsLabelledNames() {
        var s = validator.sanitise("Employee: Rahul Sharma is applying");
        assertThat(s).contains("[NAME_REDACTED]").doesNotContain("Rahul Sharma");
    }

    @Test
    void idempotent() {
        var input = "Contact john@test.com now";
        assertThat(validator.sanitise(input)).isEqualTo(validator.sanitise(validator.sanitise(input)));
    }
}
