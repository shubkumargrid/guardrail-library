package com.gridynamics.forge.guardrail.web;

import java.time.Instant;
import java.util.List;

/**
 * Structured error response returned when a guardrail violation is caught.
 */
public record GuardrailErrorResponse(
    Instant timestamp,
    int status,
    String error,
    String violationCode,
    String message,
    List<String> details
) {
}
