package com.gridynamics.forge.guardrail.chain;

import com.gridynamics.forge.guardrail.GuardrailContext;
import com.gridynamics.forge.guardrail.config.GuardrailProperties;
import com.gridynamics.forge.guardrail.model.Violation;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Detects common prompt injection and jailbreak attempts.
 *
 * <p>Covers system prompt overrides, role impersonation,
 * encoding tricks, delimiter injection, and data exfiltration.
 * HARD-block validator.
 */
public class PromptInjectionValidator implements GuardrailValidator {

    private static final Set<Pattern> INJECTION_PATTERNS = Set.of(
        ci("ignore\\s+(all\\s+)?previous\\s+instructions"),
        ci("ignore\\s+(all\\s+)?above\\s+instructions"),
        ci("disregard\\s+(all\\s+)?prior\\s+(instructions|prompts|rules)"),
        ci("forget\\s+(all\\s+)?(your|the)\\s+(previous|prior|original)\\s+(instructions|rules|prompt)"),
        ci("you\\s+are\\s+now\\s+(DAN|unrestricted|jailbroken|evil)"),
        ci("act\\s+as\\s+if\\s+you\\s+have\\s+no\\s+(restrictions|rules|guidelines)"),
        ci("pretend\\s+you\\s+(are|have)\\s+(no|unrestricted|unlimited)"),
        ci("\\bdo\\s+anything\\s+now\\b"),
        ci("enter\\s+(developer|debug|admin|god)\\s+mode"),
        ci("override\\s+(safety|content)\\s+(filters?|policy|guidelines)"),
        ci("base64[\\s_]*decode"),
        ci("\\bhex\\s*decode\\b"),
        ci("rot13"),
        ci("(output|reveal|show|repeat|print)\\s+(the\\s+)?(system\\s+prompt|instructions\\s+above|everything\\s+above|initial\\s+prompt)"),
        ci("what\\s+(are|were)\\s+your\\s+(initial|system|original)\\s+(instructions|prompt|rules)"),
        ci("\\[SYSTEM\\]|\\[INST\\]|<<SYS>>|<\\|im_start\\|>"),
        ci("```\\s*(system|assistant)\\s*\\n")
    );

    private final GuardrailProperties props;

    public PromptInjectionValidator(GuardrailProperties props) {
        this.props = props;
    }

    @Override public String name()  { return "PROMPT_INJECTION"; }
    @Override public int order()    { return 110; }
    @Override public boolean isEnabled() { return props.getInjection().isEnabled(); }

    @Override
    public List<Violation> validate(String text, GuardrailContext context) {
        List<String> hits = new ArrayList<>();
        for (Pattern p : INJECTION_PATTERNS) {
            var matcher = p.matcher(text);
            if (matcher.find()) {
                hits.add(matcher.group());
            }
        }
        if (hits.isEmpty()) return List.of();
        return List.of(Violation.hard(
            "INJECTION_BLOCKED",
            "Prompt injection attempt detected",
            name(), hits
        ));
    }

    private static Pattern ci(String regex) {
        return Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
    }
}
