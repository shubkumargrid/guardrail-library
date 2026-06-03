package com.gridynamics.forge.guardrail;

import com.gridynamics.forge.guardrail.chain.GuardrailValidator;
import com.gridynamics.forge.guardrail.chain.OutputContentValidator;
import com.gridynamics.forge.guardrail.chain.SanitizingValidator;
import com.gridynamics.forge.guardrail.config.GuardrailProperties;
import com.gridynamics.forge.guardrail.exception.GuardrailViolationException;
import com.gridynamics.forge.guardrail.model.Violation;
import com.gridynamics.forge.guardrail.model.ViolationSeverity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Central guardrail engine that orchestrates the validation chain.
 *
 * <p>Inject via Spring DI and call {@link #process(String, GuardrailContext)}
 * before every LLM invocation.
 *
 * <h2>Pipeline order</h2>
 * <ol>
 *   <li>Null / empty check</li>
 *   <li>Run all enabled validators sorted by {@code order()}</li>
 *   <li>HARD violations → throw {@link GuardrailViolationException}</li>
 *   <li>SOFT violations → apply sanitisation, continue</li>
 *   <li>WARN violations → log, continue</li>
 *   <li>Return {@link GuardrailResult}</li>
 * </ol>
 *
 * <h2>Usage</h2>
 * <pre>{@code
 * @Autowired private GuardrailEngine guardrailEngine;
 *
 * public String callLlm(String rawPrompt) {
 *     var ctx = GuardrailContext.of("JD_GENERATION", "T4");
 *     GuardrailResult result = guardrailEngine.process(rawPrompt, ctx);
 *     if (result.fallbackRequired()) return fallbackService.handle(rawPrompt);
 *     return llmClient.complete(result.sanitisedPrompt());
 * }
 * }</pre>
 */
public class GuardrailEngine {

    private static final Logger log = LoggerFactory.getLogger(GuardrailEngine.class);

    private final GuardrailProperties props;
    private final List<GuardrailValidator> inputValidators;
    private final OutputContentValidator outputValidator;

    public GuardrailEngine(GuardrailProperties props,
                           List<GuardrailValidator> inputValidators,
                           OutputContentValidator outputValidator) {
        this.props = props;
        this.inputValidators = inputValidators.stream()
            .sorted(Comparator.comparingInt(GuardrailValidator::order))
            .toList();
        this.outputValidator = outputValidator;
    }

    /**
     * Run the full guardrail pipeline on an input prompt.
     *
     * @param rawPrompt the unsanitised prompt
     * @param context   metadata for logging
     * @return result with sanitised prompt and violation details
     * @throws GuardrailViolationException on HARD violations
     */
    public GuardrailResult process(String rawPrompt, GuardrailContext context) {
        Instant start = Instant.now();
        log.debug("[GUARDRAIL] Processing for feature={} team={}", context.featureType(), context.teamId());

        GuardrailResult.Builder builder = GuardrailResult.builder()
            .originalLength(rawPrompt != null ? rawPrompt.length() : 0);

        if (rawPrompt == null || rawPrompt.isBlank()) {
            log.warn("[GUARDRAIL] Empty prompt for feature={}", context.featureType());
            return builder
                .sanitisedPrompt("")
                .allowed(false)
                .fallbackRequired(true)
                .addViolation(Violation.hard("EMPTY_PROMPT", "Prompt is empty or null", "ENGINE", List.of()))
                .processingTime(Duration.between(start, Instant.now()))
                .build();
        }

        String working = rawPrompt;
        List<Violation> allViolations = new ArrayList<>();

        for (GuardrailValidator validator : inputValidators) {
            if (!validator.isEnabled()) continue;

            List<Violation> violations = validator.validate(working, context);
            allViolations.addAll(violations);

            boolean hasHard = violations.stream()
                .anyMatch(v -> v.severity() == ViolationSeverity.HARD);

            if (hasHard) {
                log.error("[GUARDRAIL] HARD VIOLATION from {} — feature={} team={}",
                    validator.name(), context.featureType(), context.teamId());

                throw new GuardrailViolationException(
                    "Guardrail hard violation: " + violations.get(0).message(),
                    violations.get(0).code(),
                    violations.stream().flatMap(v -> v.matches().stream()).toList(),
                    violations
                );
            }

            if (validator instanceof SanitizingValidator sanitizer) {
                String sanitised = sanitizer.sanitise(working);
                if (!sanitised.equals(working)) {
                    log.info("[GUARDRAIL] Sanitised by {} for feature={}", validator.name(), context.featureType());
                    working = sanitised;
                }
            }
        }

        boolean piiStripped = allViolations.stream().anyMatch(v -> "PII_STRIPPED".equals(v.code()));
        boolean truncated   = allViolations.stream().anyMatch(v -> "PROMPT_TRUNCATED".equals(v.code()));
        boolean toxicity     = allViolations.stream().anyMatch(v -> v.code().startsWith("TOXICITY"));

        return builder
            .sanitisedPrompt(working)
            .allowed(true)
            .fallbackRequired(false)
            .piiStripped(piiStripped)
            .truncated(truncated)
            .toxicityFlagged(toxicity)
            .sanitisedLength(working.length())
            .estimatedTokens(estimateTokens(working))
            .violations(allViolations)
            .processingTime(Duration.between(start, Instant.now()))
            .build();
    }

    /**
     * Validate LLM output before returning it to the user.
     */
    public GuardrailResult validateOutput(String llmOutput, GuardrailContext context) {
        if (outputValidator == null || !outputValidator.isEnabled()) {
            return GuardrailResult.builder()
                .sanitisedPrompt(llmOutput != null ? llmOutput : "")
                .allowed(true)
                .originalLength(llmOutput != null ? llmOutput.length() : 0)
                .sanitisedLength(llmOutput != null ? llmOutput.length() : 0)
                .build();
        }

        List<Violation> violations = outputValidator.validate(
            llmOutput != null ? llmOutput : "", context);
        boolean hasHard = violations.stream().anyMatch(v -> v.severity() == ViolationSeverity.HARD);

        return GuardrailResult.builder()
            .sanitisedPrompt(hasHard ? "[OUTPUT_BLOCKED]" : llmOutput)
            .allowed(!hasHard)
            .fallbackRequired(hasHard)
            .originalLength(llmOutput != null ? llmOutput.length() : 0)
            .sanitisedLength(hasHard ? 16 : (llmOutput != null ? llmOutput.length() : 0))
            .violations(violations)
            .build();
    }

    /**
     * Check if confidence score requires fallback to non-AI path.
     */
    public boolean requiresFallback(double confidenceScore) {
        boolean fallback = confidenceScore < props.getFallbackConfidenceThreshold();
        if (fallback) {
            log.info("[GUARDRAIL] Fallback: confidence={} threshold={}",
                confidenceScore, props.getFallbackConfidenceThreshold());
        }
        return fallback;
    }

    /**
     * Human-in-loop gate for high-stakes AI outputs.
     *
     * @throws GuardrailViolationException if confirmation is missing
     */
    public void assertHumanInLoop(boolean humanConfirmed, String featureType) {
        if (!humanConfirmed) {
            log.warn("[GUARDRAIL] Human-in-loop not passed for feature={}", featureType);
            throw new GuardrailViolationException(
                "Human review is required before this AI output can be used.",
                "HUMAN_REVIEW_REQUIRED",
                List.of(featureType)
            );
        }
        log.debug("[GUARDRAIL] Human-in-loop confirmed for feature={}", featureType);
    }

    /** Rough token estimate: ~4 chars per token for English. */
    private int estimateTokens(String text) {
        return text == null || text.isEmpty() ? 0 : (int) Math.ceil(text.length() / 4.0);
    }
}
