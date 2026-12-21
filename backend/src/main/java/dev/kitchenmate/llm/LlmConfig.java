package dev.kitchenmate.llm;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class LlmConfig {

    @Bean
    public LlmProvider llmProvider(LlmProperties props) {
        var factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(100)).build());
        factory.setReadTimeout(Duration.ofSeconds(6000));
        RestClient.Builder builder = RestClient.builder().requestFactory(factory);

        return switch (props.providerOrDefault()) {
            case "openai" -> new OpenAiCompatibleProvider("openai", true, props, builder);
            case "ollama" -> new OpenAiCompatibleProvider("ollama", false, props, builder);
            case "anthropic" -> new AnthropicProvider(props, builder);
            default -> throw new IllegalStateException(
                    "Unknown LLM_PROVIDER '" + props.providerOrDefault() + "'. Use anthropic, openai or ollama.");
        };
    }
}
