package com.gridynamics.forge.guardrail.chain;

import com.gridynamics.forge.guardrail.GuardrailContext;
import com.gridynamics.forge.guardrail.config.GuardrailProperties;
import com.gridynamics.forge.guardrail.model.Violation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Detects prompts containing prohibited bias terms.
 * HARD-block — any match prevents the prompt from reaching the LLM.
 *
 * <p>Covers gender, caste, religion, age, nationality,
 * disability, appearance, marital status, and orientation.
 * Teams can extend via {@code forge.guardrail.bias.extra-terms}.
 */
public class BiasValidator implements GuardrailValidator {

    private static final Set<String> DEFAULT_BIAS_TERMS = Set.of(
        "male only", "female only", "men preferred", "women preferred",
        "he/him required", "she/her required", "no women", "no men",
        "gender preference", "boys only", "girls only",
        "brahmin only", "upper caste", "lower caste", "muslim only",
        "hindu only", "christian only", "no muslims", "no hindus",
        "caste preferred", "scheduled caste not", "obc only",
        "sikh only", "jain only", "no christians",
        "young candidates only", "no candidates above",
        "below 25 only", "maximum age", "minimum age",
        "too old", "too young", "age limit",
        "indians only", "no foreigners", "whites only",
        "no immigrants", "native speakers only",
        "no disabled", "physically fit only", "no handicapped",
        "able-bodied only", "no wheelchair",
        "height requirement", "weight requirement",
        "attractive candidates", "good looking only",
        "unmarried only", "no pregnant", "single only",
        "married preferred", "no children",
        "heterosexual only", "straight only", "no lgbtq"
    );

    private final GuardrailProperties props;
    private final Set<String> allTerms;

    public BiasValidator(GuardrailProperties props) {
        this.props = props;
        if (props.getBias().getExtraTerms() != null && !props.getBias().getExtraTerms().isEmpty()) {
            var combined = new HashSet<>(DEFAULT_BIAS_TERMS);
            combined.addAll(props.getBias().getExtraTerms());
            this.allTerms = Set.copyOf(combined);
        } else {
            this.allTerms = DEFAULT_BIAS_TERMS;
        }
    }

    @Override public String name()  { return "BIAS"; }
    @Override public int order()    { return 100; }
    @Override public boolean isEnabled() { return props.getBias().isEnabled(); }

    @Override
    public List<Violation> validate(String text, GuardrailContext context) {
        String lower = text.toLowerCase();
        List<String> hits = new ArrayList<>();
        for (String term : allTerms) {
            if (lower.contains(term)) {
                hits.add(term);
            }
        }
        if (hits.isEmpty()) return List.of();
        return List.of(Violation.hard(
            "BIAS_BLOCKED",
            "Prompt contains prohibited bias terms: " + hits,
            name(), hits
        ));
    }
}
