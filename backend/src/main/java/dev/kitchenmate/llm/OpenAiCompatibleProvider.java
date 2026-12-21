package dev.kitchenmate.llm;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.client.RestClient;

/** Works for OpenAI and for any OpenAI-compatible server, including Ollama. */
public class OpenAiCompatibleProvider implements LlmProvider {

    private final String name;
    private final boolean keyRequired;
    private final LlmProperties props;
    private final RestClient client;

    public OpenAiCompatibleProvider(String name, boolean keyRequired, LlmProperties props, RestClient.Builder builder) {
        this.name = name;
        this.keyRequired = keyRequired;
        this.props = props;
        this.client = builder.baseUrl(props.baseUrlOrDefault()).build();
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public boolean isConfigured() {
        return !keyRequired || props.hasKey();
    }

    @Override
    public String complete(String systemPrompt, String userPrompt) {
        return call(props.modelOrDefault(), systemPrompt, userPrompt, false);
    }

    @Override
    public String completeJson(String systemPrompt, String userPrompt) {
        return call(props.modelOrDefault(), systemPrompt, userPrompt, true);
    }

    @Override
    public String describeImage(String systemPrompt, String userPrompt, String base64, String mediaType) {
        List<Object> content = List.of(
                Map.<String, Object>of("type", "text", "text", userPrompt),
                Map.<String, Object>of(
                        "type", "image_url",
                        "image_url", Map.of("url", "data:" + mediaType + ";base64," + base64)));
        return call(props.visionModelOrDefault(), systemPrompt, content, true);
    }

    private String call(String model, String systemPrompt, Object userContent, boolean json) {
        if (!isConfigured()) {
            throw LlmException.notConfigured("LLM_API_KEY is not set. Add your " + name + " API key to .env and restart.");
        }
        try {
            RestClient.RequestBodySpec request = client.post().uri("/chat/completions");
            if (props.hasKey()) {
                request = request.header("Authorization", "Bearer " + props.apiKey());
            }
            Map<String, Object> body = new HashMap<>();
            body.put("model", model);
            body.put("messages", List.of(
                    Map.of("role", "system", "content", systemPrompt),
                    Map.of("role", "user", "content", userContent)));
            if (json) {
                body.put("response_format", Map.of("type", "json_object"));
            }
            JsonNode response = request
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);
            JsonNode text = response == null ? null : response.path("choices").path(0).path("message").path("content");
            if (text == null || text.isMissingNode()) {
                throw LlmException.failed(name + " returned an unexpected response.", null);
            }
            return text.asText();
        } catch (LlmException e) {
            throw e;
        } catch (Exception e) {
            throw LlmException.failed(name + " request failed: " + e.getMessage(), e);
        }
    }
}
