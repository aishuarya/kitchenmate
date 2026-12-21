package dev.kitchenmate.llm;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import org.springframework.web.client.RestClient;

public class AnthropicProvider implements LlmProvider {

    private final LlmProperties props;
    private final RestClient client;

    public AnthropicProvider(LlmProperties props, RestClient.Builder builder) {
        this.props = props;
        this.client = builder.baseUrl(props.baseUrlOrDefault()).build();
    }

    @Override
    public String name() {
        return "anthropic";
    }

    @Override
    public boolean isConfigured() {
        return props.hasKey();
    }

    @Override
    public String complete(String systemPrompt, String userPrompt) {
        return send(props.modelOrDefault(), systemPrompt, List.of(Map.<String, Object>of(
                "role", "user",
                "content", userPrompt)));
    }

    @Override
    public String describeImage(String systemPrompt, String userPrompt, String base64, String mediaType) {
        List<Object> content = List.of(
                Map.<String, Object>of(
                        "type", "image",
                        "source", Map.of("type", "base64", "media_type", mediaType, "data", base64)),
                Map.<String, Object>of("type", "text", "text", userPrompt));
        return send(props.visionModelOrDefault(), systemPrompt, List.of(Map.<String, Object>of(
                "role", "user",
                "content", content)));
    }

    private String send(String model, String systemPrompt, List<Map<String, Object>> messages) {
        if (!isConfigured()) {
            throw LlmException.notConfigured("LLM_API_KEY is not set. Add your Anthropic API key to .env and restart.");
        }
        try {
            JsonNode response = client.post()
                    .uri("/v1/messages")
                    .header("x-api-key", props.apiKey())
                    .header("anthropic-version", "2023-06-01")
                    .body(Map.of(
                            "model", model,
                            "max_tokens", 4096,
                            "system", systemPrompt,
                            "messages", messages))
                    .retrieve()
                    .body(JsonNode.class);
            JsonNode text = response == null ? null : response.path("content").path(0).path("text");
            if (text == null || text.isMissingNode()) {
                throw LlmException.failed("Anthropic returned an unexpected response.", null);
            }
            return text.asText();
        } catch (LlmException e) {
            throw e;
        } catch (Exception e) {
            throw LlmException.failed("Anthropic request failed: " + e.getMessage(), e);
        }
    }
}
