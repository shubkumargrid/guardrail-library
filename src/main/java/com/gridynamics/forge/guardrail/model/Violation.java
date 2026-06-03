package com.gridynamics.forge.guardrail.model;

import java.time.Instant;
import java.util.List;

/**
 * A single guardrail violation detected during pipeline processing.
 *
 * @param code       Machine-readable code (e.g. {@code BIAS_BLOCKED}, {@code PII_STRIPPED})
 * @param message    Human-readable explanation
 * @param severity   How severely this violation affects processing
 * @param detector   Which validator produced this violation
 * @param matches    Specific terms/patterns that triggered the violation
 * @param timestamp  When the violation was detected
 */
public record Violation(
    String code,
    String message,
    ViolationSeverity severity,
    String detector,
    List<String> matches,
    Instant timestamp
) {
    public Violation(String code, String message, ViolationSeverity severity,
                     String detector, List<String> matches) {
        this(code, message, severity, detector, matches, Instant.now());
    }

    public static Violation hard(String code, String message, String detector, List<String> matches) {
        return new Violation(code, message, ViolationSeverity.HARD, detector, matches);
    }

    public static Violation soft(String code, String message, String detector, List<String> matches) {
        return new Violation(code, message, ViolationSeverity.SOFT, detector, matches);
    }

    public static Violation warn(String code, String message, String detector, List<String> matches) {
        return new Violation(code, message, ViolationSeverity.WARN, detector, matches);
    }
}
