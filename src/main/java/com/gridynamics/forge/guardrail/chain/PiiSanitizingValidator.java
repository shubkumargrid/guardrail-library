package com.gridynamics.forge.guardrail.chain;

import com.gridynamics.forge.guardrail.GuardrailContext;
import com.gridynamics.forge.guardrail.config.GuardrailProperties;
import com.gridynamics.forge.guardrail.model.Violation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Strips PII from prompts before they reach external LLM APIs.
 *
 * <p>Covers: email, phone (Indian + intl), Aadhaar, PAN, credit card,
 * IP address, passport, DOB, SSN, IFSC, and labelled names.
 */
public class PiiSanitizingValidator implements SanitizingValidator {

    private final GuardrailProperties props;
    private final Map<String, PatternReplacement> patterns;

    public PiiSanitizingValidator(GuardrailProperties props) {
        this.props = props;
        this.patterns = buildPatterns();
    }

    @Override public String name()  { return "PII"; }
    @Override public int order()    { return 200; }
    @Override public boolean isEnabled() { return props.getPii().isEnabled(); }

    @Override
    public List<Violation> validate(String text, GuardrailContext context) {
        List<String> detectedTypes = new ArrayList<>();
        for (var entry : patterns.entrySet()) {
            if (entry.getValue().pattern.matcher(text).find()) {
                detectedTypes.add(entry.getKey());
            }
        }
        if (detectedTypes.isEmpty()) return List.of();
        return List.of(Violation.soft(
            "PII_STRIPPED",
            "PII detected and redacted: " + detectedTypes,
            name(), detectedTypes
        ));
    }

    @Override
    public String sanitise(String text) {
        String result = text;
        for (var entry : patterns.entrySet()) {
            PatternReplacement pr = entry.getValue();
            result = pr.pattern.matcher(result).replaceAll(pr.replacement);
        }
        return sanitiseLabelledNames(result);
    }

    private String sanitiseLabelledNames(String text) {
        Pattern labelledName = Pattern.compile(
            "(?:name|employee|candidate|applicant|recruiter|manager|supervisor)"
                + "\\s*:\\s*[A-Z][a-z]+(?:\\s[A-Z][a-z]+)+",
            Pattern.CASE_INSENSITIVE
        );
        return labelledName.matcher(text).replaceAll(
            m -> m.group().replaceAll(":\\s*.*", ": [NAME_REDACTED]")
        );
    }

    private static Map<String, PatternReplacement> buildPatterns() {
        Map<String, PatternReplacement> m = new LinkedHashMap<>();

        m.put("EMAIL", pr(
            "[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}",
            Pattern.CASE_INSENSITIVE, "[EMAIL_REDACTED]"));
        // Specific numeric PII must run before generic PHONE_INTL, which otherwise
        // matches spaced Aadhaar groups and contiguous credit-card digits.
        m.put("AADHAAR", pr(
            "\\b[2-9]\\d{3}[\\s\\-]?\\d{4}[\\s\\-]?\\d{4}\\b", 0, "[AADHAAR_REDACTED]"));
        m.put("PAN", pr(
            "\\b[A-Z]{5}\\d{4}[A-Z]\\b", 0, "[PAN_REDACTED]"));
        m.put("CREDIT_CARD", pr(
            "\\b(?:4[0-9]{12}(?:[0-9]{3})?|5[1-5][0-9]{14}|3[47][0-9]{13}|6(?:011|5[0-9]{2})[0-9]{12})\\b",
            0, "[CARD_REDACTED]"));
        m.put("IP_ADDRESS", pr(
            "\\b(?:(?:25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\.){3}(?:25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\b",
            0, "[IP_REDACTED]"));
        m.put("PASSPORT_IN", pr(
            "\\b[A-Z][1-9]\\d{6}\\b", 0, "[PASSPORT_REDACTED]"));
        m.put("DOB", pr(
            "\\b(?:0[1-9]|[12]\\d|3[01])[/\\-](?:0[1-9]|1[0-2])[/\\-](?:19|20)\\d{2}\\b",
            0, "[DOB_REDACTED]"));
        m.put("SSN", pr(
            "\\b\\d{3}-\\d{2}-\\d{4}\\b", 0, "[SSN_REDACTED]"));
        m.put("IFSC", pr(
            "\\b[A-Z]{4}0[A-Z0-9]{6}\\b", 0, "[IFSC_REDACTED]"));
        m.put("PHONE_IN", pr(
            "(?:\\+91[\\-\\s]?)?[6-9]\\d{9}", 0, "[PHONE_REDACTED]"));
        m.put("PHONE_INTL", pr(
            "\\+?\\d{1,3}[\\-\\s]?\\(?\\d{2,4}\\)?[\\-\\s]?\\d{3,4}[\\-\\s]?\\d{3,4}",
            0, "[PHONE_REDACTED]"));

        return m;
    }

    private static PatternReplacement pr(String regex, int flags, String replacement) {
        return new PatternReplacement(Pattern.compile(regex, flags), replacement);
    }

    private record PatternReplacement(Pattern pattern, String replacement) {}
}
