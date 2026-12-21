package dev.kitchenmate.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.kitchenmate.llm.LlmException;
import dev.kitchenmate.llm.LlmProvider;
import java.util.List;
import org.junit.jupiter.api.Test;

class PhotoServiceTest {

    private static PhotoService service(String reply) {
        LlmProvider provider = new LlmProvider() {
            public String name() { return "stub"; }
            public boolean isConfigured() { return true; }
            public String complete(String system, String user) { return reply; }
            @Override
            public String describeImage(String system, String user, String base64, String mediaType) { return reply; }
        };
        return new PhotoService(provider, new ObjectMapper());
    }

    @Test
    void parsesIngredientsAndDeduplicates() {
        var result = service("{\"ingredients\":[\"Tomato\",\"eggs\",\"tomato\",\" \"]}")
                .detectIngredients(new PhotoRequest("AAAA", "image/jpeg"));
        assertEquals(List.of("tomato", "eggs"), result);
    }

    @Test
    void acceptsBareArrayAndDataUrl() {
        var result = service("```json\n[\"milk\"]\n```")
                .detectIngredients(new PhotoRequest("data:image/jpeg;base64,AAAA", null));
        assertEquals(List.of("milk"), result);
    }

    @Test
    void rejectsUnsupportedImageType() {
        assertThrows(LlmException.class,
                () -> service("{}").detectIngredients(new PhotoRequest("AAAA", "image/tiff")));
    }

    @Test
    void failsOnUnreadableOutput() {
        assertThrows(LlmException.class,
                () -> service("I see some food").detectIngredients(new PhotoRequest("AAAA", "image/jpeg")));
    }
}
