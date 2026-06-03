package com.gridynamics.forge.guardrail.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Externalised configuration under {@code forge.guardrail.*}.
 */
@ConfigurationProperties(prefix = "forge.guardrail")
public class GuardrailProperties {

    private int maxPromptLength = 8000;
    private double fallbackConfidenceThreshold = 0.7;

    private PiiProperties pii = new PiiProperties();
    private BiasProperties bias = new BiasProperties();
    private InjectionProperties injection = new InjectionProperties();
    private ToxicityProperties toxicity = new ToxicityProperties();
    private OutputProperties output = new OutputProperties();

    public int getMaxPromptLength() { return maxPromptLength; }
    public void setMaxPromptLength(int v) { this.maxPromptLength = v; }

    public double getFallbackConfidenceThreshold() { return fallbackConfidenceThreshold; }
    public void setFallbackConfidenceThreshold(double v) { this.fallbackConfidenceThreshold = v; }

    public PiiProperties getPii() { return pii; }
    public void setPii(PiiProperties v) { this.pii = v; }

    public BiasProperties getBias() { return bias; }
    public void setBias(BiasProperties v) { this.bias = v; }

    public InjectionProperties getInjection() { return injection; }
    public void setInjection(InjectionProperties v) { this.injection = v; }

    public ToxicityProperties getToxicity() { return toxicity; }
    public void setToxicity(ToxicityProperties v) { this.toxicity = v; }

    public OutputProperties getOutput() { return output; }
    public void setOutput(OutputProperties v) { this.output = v; }

    // ── Nested ──

    public static class PiiProperties {
        private boolean enabled = true;
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean v) { this.enabled = v; }
    }

    public static class BiasProperties {
        private boolean enabled = true;
        private List<String> extraTerms = List.of();
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean v) { this.enabled = v; }
        public List<String> getExtraTerms() { return extraTerms; }
        public void setExtraTerms(List<String> v) { this.extraTerms = v; }
    }

    public static class InjectionProperties {
        private boolean enabled = true;
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean v) { this.enabled = v; }
    }

    public static class ToxicityProperties {
        private boolean enabled = true;
        private boolean hardBlock = false;
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean v) { this.enabled = v; }
        public boolean isHardBlock() { return hardBlock; }
        public void setHardBlock(boolean v) { this.hardBlock = v; }
    }

    public static class OutputProperties {
        private boolean enabled = true;
        private boolean checkPiiLeakage = true;
        private boolean checkSystemLeak = true;
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean v) { this.enabled = v; }
        public boolean isCheckPiiLeakage() { return checkPiiLeakage; }
        public void setCheckPiiLeakage(boolean v) { this.checkPiiLeakage = v; }
        public boolean isCheckSystemLeak() { return checkSystemLeak; }
        public void setCheckSystemLeak(boolean v) { this.checkSystemLeak = v; }
    }
}
