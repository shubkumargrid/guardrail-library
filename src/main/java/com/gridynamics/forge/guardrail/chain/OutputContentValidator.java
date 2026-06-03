package com.gridynamics.forge.guardrail.chain;

import com.gridynamics.forge.guardrail.GuardrailContext;
import com.gridynamics.forge.guardrail.config.GuardrailProperties;
import com.gridynamics.forge.guardrail.model.Violation;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Validates LLM <em>output</em> before it is returned to the user.
 *
 * <p>Checks for leaked system prompts and unredacted PII in responses.
 * Not part of the input chain — invoke via
 * {@code GuardrailEngine.validateOutput(...)}.
 */
public class OutputContentValidator implements GuardrailValidator {

    private static final Pattern EMAIL =
        Pattern.compile("[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}", Pattern.CASE_INSENSITIVE);
    private static final Pattern PHONE =
        Pattern.compile("(?:\\+91[\\-\\s]?)?[6-9]\\d{9}");

    private static final Set<String> SYSTEM_LEAK_INDICATORS = Set.of(
        "you are a helpful assistant",
        "system prompt:",
        "<<sys>>",
        "[system]",
        "my instructions are",
        "i was instructed to"
    );

    private final GuardrailProperties props;

    public OutputContentValidator(GuardrailProperties props) {
        this.props = props;
    }

    @Override public String name()  { return "OUTPUT_CONTENT"; }
    @Override public int order()    { return 500; }
    @Override public boolean isEnabled() { return props.getOutput().isEnabled(); }

    @Override
    public List<Violation> validate(String text, GuardrailContext context) {
        List<Violation> violations = new ArrayList<>();

        if (props.getOutput().isCheckPiiLeakage()) {
            if (EMAIL.matcher(text).find())
                violations.add(Violation.warn("OUTPUT_PII_EMAIL", "LLM output contains email", name(), List.of()));
            if (PHONE.matcher(text).find())
                violations.add(Violation.warn("OUTPUT_PII_PHONE", "LLM output contains phone", name(), List.of()));
        }

        if (props.getOutput().isCheckSystemLeak()) {
            String lower = text.toLowerCase();
            for (String indicator : SYSTEM_LEAK_INDICATORS) {
                if (lower.contains(indicator)) {
                    violations.add(Violation.hard(
                        "OUTPUT_SYSTEM_LEAK",
                        "LLM output may contain leaked system prompt",
                        name(), List.of(indicator)
                    ));
                    break;
                }
            }
        }
        return violations;
    }
}
