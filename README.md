# Forge AI Guardrail Library

**Group:** `com.gridynamics.forge` | **Artifact:** `forge-ai-guardrail` | **Version:** `2.0.0`

Shared AI guardrail library for the Gridynamics Forge platform. Add the dependency and Spring Boot auto-configuration wires everything up — no manual bean definitions needed.

---

## Features

| Feature | Type | Description |
|---------|------|-------------|
| **PII Sanitization** | Soft | Strips emails, phones, Aadhaar, PAN, credit cards, IPs, SSN, passport, DOB, IFSC, labelled names |
| **Bias Detection** | Hard Block | Gender, caste, religion, age, nationality, disability, appearance, marital, orientation |
| **Prompt Injection Defence** | Hard Block | System prompt overrides, role impersonation, encoding tricks, delimiter injection |
| **Toxicity Detection** | Warn (configurable) | Toxic, abusive, threatening language |
| **Input Length Enforcement** | Soft | Truncates prompts exceeding max length |
| **Output Validation** | Configurable | Checks LLM responses for PII leakage and system prompt leaks |
| **Human-in-Loop Gate** | Hard Block | Requires human confirmation before high-stakes outputs |
| **Confidence Fallback** | Routing | Falls back to non-AI path when confidence < threshold |
| **SPI Extensibility** | Architecture | Teams inject custom validators without modifying the library |

---

## Quick Start

### 1. Add dependency

```xml
<dependency>
    <groupId>com.gridynamics.forge</groupId>
    <artifactId>forge-ai-guardrail</artifactId>
    <version>2.0.0</version>
</dependency>
```

### 2. Use it

```java
@Autowired
private GuardrailEngine guardrailEngine;

public String callLlm(String rawPrompt) {
    var ctx = GuardrailContext.of("JD_GENERATION", "T4");

    GuardrailResult result = guardrailEngine.process(rawPrompt, ctx);
    if (result.fallbackRequired()) {
        return fallbackService.handle(rawPrompt);
    }

    String llmResponse = llmClient.complete(result.sanitisedPrompt());

    GuardrailResult outputCheck = guardrailEngine.validateOutput(llmResponse, ctx);
    if (!outputCheck.allowed()) {
        return "Unable to generate content. Please try rephrasing.";
    }
    return llmResponse;
}
```

### 3. Configure (optional)

```yaml
forge:
  guardrail:
    max-prompt-length: 8000
    fallback-confidence-threshold: 0.7
    pii:
      enabled: true
    bias:
      enabled: true
      extra-terms:
        - "custom blocked phrase"
    injection:
      enabled: true
    toxicity:
      enabled: true
      hard-block: false
    output:
      enabled: true
      check-pii-leakage: true
      check-system-leak: true
```

---

## Custom Validators (SPI)

Implement `CustomGuardrailValidator` in your project — it's auto-discovered:

```java
@Component
public class RecruitingComplianceValidator implements CustomGuardrailValidator {
    @Override public String name()  { return "RECRUITING_COMPLIANCE"; }
    @Override public int order()    { return 950; }

    @Override
    public List<Violation> validate(String text, GuardrailContext context) {
        // your domain logic
        return List.of();
    }
}
```

---

## Building & Publishing

```bash
mvn clean install          # local install
mvn clean deploy           # publish to Nexus/Artifactory
```

### Publishing to Nexus / Artifactory

1. Update `<distributionManagement>` in `pom.xml` with your repository URLs
2. Add credentials to `~/.m2/settings.xml`:
   ```xml
   <server>
       <id>forge-releases</id>
       <username>${env.NEXUS_USER}</username>
       <password>${env.NEXUS_PASS}</password>
   </server>
   ```
3. Run `mvn clean deploy`
4. Consuming teams add the dependency + repository to their `pom.xml`

### Publishing to GitHub Packages

1. Set `<distributionManagement>` URL to `https://maven.pkg.github.com/gridynamics/forge-ai-guardrail`
2. Add GitHub PAT to `~/.m2/settings.xml`
3. Run `mvn clean deploy`

---

## Project Structure

```
forge-ai-guardrail/
├── pom.xml
├── README.md
└── src/
    ├── main/java/com/gridynamics/forge/guardrail/
    │   ├── GuardrailEngine.java            # Main entry point
    │   ├── GuardrailContext.java            # Pipeline context
    │   ├── GuardrailResult.java             # Pipeline result
    │   ├── config/
    │   │   ├── GuardrailAutoConfiguration.java
    │   │   └── GuardrailProperties.java
    │   ├── exception/
    │   │   └── GuardrailViolationException.java
    │   ├── chain/
    │   │   ├── GuardrailValidator.java      # Validator interface
    │   │   ├── SanitizingValidator.java      # Sanitizer interface
    │   │   ├── InputLengthValidator.java
    │   │   ├── BiasValidator.java
    │   │   ├── PiiSanitizingValidator.java
    │   │   ├── PromptInjectionValidator.java
    │   │   ├── ToxicityValidator.java
    │   │   └── OutputContentValidator.java
    │   ├── model/
    │   │   ├── Violation.java
    │   │   └── ViolationSeverity.java
    │   └── spi/
    │       └── CustomGuardrailValidator.java
    ├── main/resources/META-INF/spring/
    │   └── org.springframework.boot.autoconfigure.AutoConfiguration.imports
    └── test/java/com/gridynamics/forge/guardrail/
        ├── GuardrailEngineTest.java
        ├── chain/
        │   ├── BiasValidatorTest.java
        │   ├── PiiSanitizingValidatorTest.java
        │   ├── PromptInjectionValidatorTest.java
        │   └── InputLengthValidatorTest.java
        └── integration/
            └── GuardrailAutoConfigurationTest.java
```
# guardrail-library
