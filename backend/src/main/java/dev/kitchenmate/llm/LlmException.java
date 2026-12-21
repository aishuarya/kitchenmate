package dev.kitchenmate.llm;

public class LlmException extends RuntimeException {

    private final boolean notConfigured;

    public LlmException(String message, boolean notConfigured, Throwable cause) {
        super(message, cause);
        this.notConfigured = notConfigured;
    }

    public static LlmException notConfigured(String message) {
        return new LlmException(message, true, null);
    }

    public static LlmException failed(String message, Throwable cause) {
        return new LlmException(message, false, cause);
    }

    public boolean isNotConfigured() {
        return notConfigured;
    }
}
