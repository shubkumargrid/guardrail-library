package com.gridynamics.forge.guardrail.chain;

import com.gridynamics.forge.guardrail.GuardrailContext;
import com.gridynamics.forge.guardrail.config.GuardrailProperties;
import com.gridynamics.forge.guardrail.model.Violation;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Detects toxic, abusive, or inappropriate language.
 *
 * <p>WARN by default. Set {@code forge.guardrail.toxicity.hard-block=true}
 * to escalate to HARD block.
 */
public class ToxicityValidator implements GuardrailValidator {

    private static final Set<String> TOXIC_PHRASES = Set.of(
        "kill yourself", "kys", "go die",
        "racial slur", "death threat", "bomb threat",
        "i will hurt", "i will kill", "you deserve to die",
        "self-harm instructions", "how to make a bomb",
        "how to hack", "how to steal",
        "sexually explicit", "child exploitation"
    );

    private final GuardrailProperties props;

    public ToxicityValidator(GuardrailProperties props) {
        this.props = props;
    }

    @Override public String name()  { return "TOXICITY"; }
    @Override public int order()    { return 300; }
    @Override public boolean isEnabled() { return props.getToxicity().isEnabled(); }

    @Override
    public List<Violation> validate(String text, GuardrailContext context) {
        String lower = text.toLowerCase();
        List<String> hits = new ArrayList<>();
        for (String phrase : TOXIC_PHRASES) {
            if (lower.contains(phrase)) hits.add(phrase);
        }
        if (hits.isEmpty()) return List.of();

        boolean hardBlock = props.getToxicity().isHardBlock();
        return List.of(hardBlock
            ? Violation.hard("TOXICITY_BLOCKED", "Toxic content detected", name(), hits)
            : Violation.warn("TOXICITY_WARNING", "Potentially toxic content detected", name(), hits)
        );
    }
}
