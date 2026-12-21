package dev.kitchenmate;

import dev.kitchenmate.llm.LlmProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(LlmProperties.class)
public class KitchenMateApplication {
    public static void main(String[] args) {
        SpringApplication.run(KitchenMateApplication.class, args);
    }
}
