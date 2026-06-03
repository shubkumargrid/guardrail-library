package com.gridynamics.forge.guardrail.config;

import com.gridynamics.forge.guardrail.GuardrailEngine;
import com.gridynamics.forge.guardrail.chain.*;
import com.gridynamics.forge.guardrail.spi.CustomGuardrailValidator;
import com.gridynamics.forge.guardrail.web.GuardrailExceptionHandler;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import java.util.ArrayList;
import java.util.List;

/**
 * Spring Boot auto-configuration for the guardrail library.
 * Activated automatically when this JAR is on the classpath.
 * All beans are conditional — if a team defines their own, auto-config backs off.
 */
@AutoConfiguration
@EnableConfigurationProperties(GuardrailProperties.class)
public class GuardrailAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public InputLengthValidator inputLengthValidator(GuardrailProperties props) {
        return new InputLengthValidator(props);
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(prefix = "forge.guardrail.bias", name = "enabled", matchIfMissing = true)
    public BiasValidator biasValidator(GuardrailProperties props) {
        return new BiasValidator(props);
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(prefix = "forge.guardrail.pii", name = "enabled", matchIfMissing = true)
    public PiiSanitizingValidator piiSanitizingValidator(GuardrailProperties props) {
        return new PiiSanitizingValidator(props);
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(prefix = "forge.guardrail.injection", name = "enabled", matchIfMissing = true)
    public PromptInjectionValidator promptInjectionValidator(GuardrailProperties props) {
        return new PromptInjectionValidator(props);
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(prefix = "forge.guardrail.toxicity", name = "enabled", matchIfMissing = true)
    public ToxicityValidator toxicityValidator(GuardrailProperties props) {
        return new ToxicityValidator(props);
    }

    @Bean
    @ConditionalOnMissingBean
    public OutputContentValidator outputContentValidator(GuardrailProperties props) {
        return new OutputContentValidator(props);
    }

    @Bean
    @ConditionalOnMissingBean
    public GuardrailEngine guardrailEngine(
            GuardrailProperties props,
            List<GuardrailValidator> builtInValidators,
            List<CustomGuardrailValidator> customValidators,
            OutputContentValidator outputValidator) {

        List<GuardrailValidator> all = new ArrayList<>(builtInValidators);
        all.addAll(customValidators);
        return new GuardrailEngine(props, all, outputValidator);
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnWebApplication
    public GuardrailExceptionHandler guardrailExceptionHandler() {
        return new GuardrailExceptionHandler();
    }
}
