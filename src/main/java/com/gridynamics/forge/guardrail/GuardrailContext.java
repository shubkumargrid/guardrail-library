package com.gridynamics.forge.guardrail;

import java.time.Instant;
import java.util.UUID;

/**
 * Context passed through the guardrail pipeline for logging and routing.
 *
 * @param featureType    AI feature invoking the guardrail (e.g. "JD_GENERATION", "CHATBOT")
 * @param teamId         Which team is invoking (e.g. "T1"–"T6")
 * @param correlationId  Distributed trace / HTTP correlation ID
 * @param userRole       Role of the triggering user (e.g. "RECRUITER", "CANDIDATE", "SYSTEM")
 * @param requestId      Unique ID for this guardrail invocation (auto-generated)
 * @param timestamp      When the request was created
 */
public record GuardrailContext(
    String featureType,
    String teamId,
    String correlationId,
    String userRole,
    String requestId,
    Instant timestamp
) {
    public GuardrailContext {
        if (featureType == null || featureType.isBlank())
            throw new IllegalArgumentException("featureType must not be blank");
        if (teamId == null || teamId.isBlank())
            throw new IllegalArgumentException("teamId must not be blank");
        if (requestId == null) requestId = UUID.randomUUID().toString();
        if (timestamp == null) timestamp = Instant.now();
    }

    public static GuardrailContext of(String featureType, String teamId) {
        return new GuardrailContext(featureType, teamId, null, "SYSTEM", null, null);
    }

    public static GuardrailContext of(String featureType, String teamId,
                                      String correlationId, String userRole) {
        return new GuardrailContext(featureType, teamId, correlationId, userRole, null, null);
    }
}
