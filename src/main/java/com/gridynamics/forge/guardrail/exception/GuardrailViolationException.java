package com.gridynamics.forge.guardrail.exception;

import com.gridynamics.forge.guardrail.model.Violation;

import java.util.List;

/**
 * Thrown when a guardrail detects a hard violation that must block processing.
 * Consumers should catch this and return an appropriate HTTP 422 / fallback response.
 */
public class GuardrailViolationException extends RuntimeException {

    private final String violationCode;
    private final List<String> details;
    private final List<Violation> violations;

    public GuardrailViolationException(String message, String violationCode, List<String> details) {
        super(message);
        this.violationCode = violationCode;
        this.details = details != null ? List.copyOf(details) : List.of();
        this.violations = List.of();
    }

    public GuardrailViolationException(String message, String violationCode,
                                        List<String> details, List<Violation> violations) {
        super(message);
        this.violationCode = violationCode;
        this.details = details != null ? List.copyOf(details) : List.of();
        this.violations = violations != null ? List.copyOf(violations) : List.of();
    }

    public String getViolationCode()     { return violationCode; }
    public List<String> getDetails()     { return details; }
    public List<Violation> getViolations(){ return violations; }
}
