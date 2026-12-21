package dev.kitchenmate.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.kitchenmate.llm.LlmException;
import dev.kitchenmate.llm.LlmProvider;
import java.util.List;
import org.junit.jupiter.api.Test;

class RecipeServiceTest {

    private static LlmProvider stub(String... replies) {
        int[] i = {0};
        return new LlmProvider() {
            public String name() { return "stub"; }
            public boolean isConfigured() { return true; }
            public String complete(String system, String user) { return replies[Math.min(i[0]++, replies.length - 1)]; }
        };
    }

    private static List<RecipeDto> run(LlmProvider p) {
        return new RecipeService(p, new ObjectMapper()).suggest(new SuggestRequest(List.of("eggs"), null, 1));
    }

    @Test
    void parsesRecipesObject() {
        var result = run(stub("{\"recipes\":[{\"title\":\"Omelette\",\"steps\":[\"Whisk\",\"Cook\"],\"extra\":1}]}"));
        assertEquals("Omelette", result.get(0).title());
        assertEquals(2, result.get(0).steps().size());
    }

    @Test
    void parsesArrayWrappedInCodeFences() {
        var result = run(stub("```json\n[{\"title\":\"Omelette\"}]\n```"));
        assertEquals("Omelette", result.get(0).title());
    }

    @Test
    void parsesSingleRecipeObject() {
        var result = run(stub("Here you go: {\"title\":\"Omelette\",\"steps\":[\"Cook\"]}"));
        assertEquals("Omelette", result.get(0).title());
    }

    @Test
    void retriesOnceAfterUnreadableOutput() {
        var result = run(stub("sorry, no recipes", "{\"recipes\":[{\"title\":\"Omelette\"}]}"));
        assertEquals("Omelette", result.get(0).title());
    }

    @Test
    void failsAfterRepeatedUnreadableOutput() {
        assertThrows(LlmException.class, () -> run(stub("nope")));
    }
}
