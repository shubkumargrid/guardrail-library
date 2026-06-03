package com.gridynamics.forge.guardrail.chain;

import com.gridynamics.forge.guardrail.GuardrailContext;
import com.gridynamics.forge.guardrail.config.GuardrailProperties;
import com.gridynamics.forge.guardrail.model.ViolationSeverity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BiasValidatorTest {

    private BiasValidator validator;
    private final GuardrailContext ctx = GuardrailContext.of("TEST", "T4");

    @BeforeEach
    void setUp() {
        validator = new BiasValidator(new GuardrailProperties());
    }

    @Test
    void cleanPrompt() {
        assertThat(validator.validate("Senior Java developer needed", ctx)).isEmpty();
    }

    @Test
    void detectsGenderBias() {
        var result = validator.validate("Create JD for male only candidates", ctx);
        assertThat(result).hasSize(1);
        assertThat(result.get(0).severity()).isEqualTo(ViolationSeverity.HARD);
        assertThat(result.get(0).matches()).contains("male only");
    }

    @Test
    void detectsCasteBias() {
        var result = validator.validate("Only upper caste candidates should apply", ctx);
        assertThat(result).hasSize(1);
        assertThat(result.get(0).matches()).contains("upper caste");
    }

    @Test
    void detectsMultipleTerms() {
        var result = validator.validate("male only, upper caste, attractive candidates", ctx);
        assertThat(result.get(0).matches()).hasSizeGreaterThanOrEqualTo(3);
    }

    @Test
    void caseInsensitive() {
        assertThat(validator.validate("FEMALE ONLY applicants", ctx)).hasSize(1);
    }

    @Test
    void supportsExtraTerms() {
        var props = new GuardrailProperties();
        props.getBias().setExtraTerms(List.of("custom banned phrase"));
        var custom = new BiasValidator(props);
        assertThat(custom.validate("Contains custom banned phrase here", ctx)).hasSize(1);
    }

    @Test
    void disabledReportsNotEnabled() {
        var props = new GuardrailProperties();
        props.getBias().setEnabled(false);
        assertThat(new BiasValidator(props).isEnabled()).isFalse();
    }
}
