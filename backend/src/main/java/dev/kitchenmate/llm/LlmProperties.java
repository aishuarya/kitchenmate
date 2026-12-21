package dev.kitchenmate.llm;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "kitchenmate.llm")
public record LlmProperties(String provider, String apiKey, String model, String visionModel, String baseUrl) {

    public String providerOrDefault() {
        return provider == null || provider.isBlank() ? "anthropic" : provider.trim().toLowerCase();
    }

    public boolean hasKey() {
        return apiKey != null && !apiKey.isBlank();
    }

    public String modelOrDefault() {
        if (model != null && !model.isBlank()) return model.trim();
        return switch (providerOrDefault()) {
            case "openai" -> "gpt-4o-mini";
            case "ollama" -> "llama3.1";
            default -> "claude-sonnet-5-5";
        };
    }

    /** Model used for photos. Anthropic and OpenAI models accept images; Ollama needs a vision model. */
    public String visionModelOrDefault() {
        if (visionModel != null && !visionModel.isBlank()) return visionModel.trim();
        if ("ollama".equals(providerOrDefault())) return "llama3.2-vision";
        return modelOrDefault();
    }

    public String baseUrlOrDefault() {
        if (baseUrl != null && !baseUrl.isBlank()) return baseUrl.trim().replaceAll("/+$", "");
        return switch (providerOrDefault()) {
            case "openai" -> "https://api.openai.com/v1";
            case "ollama" -> "http://host.docker.internal:11434/v1";
            default -> "https://api.anthropic.com";
        };
    }
}
