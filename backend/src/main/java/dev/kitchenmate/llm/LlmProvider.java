package dev.kitchenmate.llm;

/** A minimal text-in, text-out LLM abstraction so the backend stays provider-agnostic. */
public interface LlmProvider {

    String name();

    /** True when the provider has what it needs (e.g. an API key) to answer requests. */
    boolean isConfigured();

    String complete(String systemPrompt, String userPrompt);

    /**
     * Like {@link #complete} but asks the provider to return a single JSON object when it
     * supports that (OpenAI-compatible servers, including Ollama). Others fall back to plain text.
     */
    default String completeJson(String systemPrompt, String userPrompt) {
        return complete(systemPrompt, userPrompt);
    }

    /** Sends one base64-encoded image plus a prompt to a vision-capable model. */
    default String describeImage(String systemPrompt, String userPrompt, String base64, String mediaType) {
        throw LlmException.failed("Image input is not supported by the " + name() + " provider.", null);
    }
}
