package dev.kitchenmate.recipe;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.kitchenmate.llm.LlmException;
import dev.kitchenmate.llm.LlmProvider;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class RecipeService {

    private static final Logger log = LoggerFactory.getLogger(RecipeService.class);
    private static final int MAX_ATTEMPTS = 2;

    private static final String SYSTEM_PROMPT = """
            You are KitchenMate, a practical home-cooking assistant.
            Suggest recipes that make the best use of the ingredients the user already has.
            Respond with ONLY a JSON object, no prose and no markdown fences, in exactly this shape:
            {"recipes": [
              {"title": "string", "imageQuery": "generic dish name of 1-3 words, e.g. shakshuka",
               "description": "one sentence",
               "prepMinutes": 10, "cookMinutes": 20, "servings": 2,
               "ingredients": ["200 g pasta", "1 tbsp olive oil"],
               "missingIngredients": ["items beyond the user's ingredients and basic staples like salt, oil, water"],
               "steps": ["short step", "short step"]}
            ]}
            All numbers must be plain integers. Keep descriptions and steps short.
            Prefer recipes that need few or no missing ingredients.
            """;

    private final LlmProvider llm;
    private final ObjectMapper mapper;

    public RecipeService(LlmProvider llm, ObjectMapper mapper) {
        this.llm = llm;
        this.mapper = mapper.copy().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    public List<RecipeDto> suggest(SuggestRequest request) {
        int count = request.count() == null ? 2 : request.count();
        StringBuilder prompt = new StringBuilder()
                .append("Ingredients I have: ")
                .append(String.join(", ", request.ingredients()))
                .append(".\nSuggest ").append(count).append(" recipes.");
        if (request.dietary() != null && !request.dietary().isBlank()) {
            prompt.append("\nDietary requirements: ").append(request.dietary()).append('.');
        }

        LlmException last = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            String raw = llm.completeJson(SYSTEM_PROMPT, prompt.toString());
            try {
                List<RecipeDto> recipes = parse(raw);
                if (!recipes.isEmpty()) return recipes;
                log.warn("Attempt {}: model returned no recipes. Raw output: {}", attempt, raw);
            } catch (LlmException e) {
                last = e;
                log.warn("Attempt {}: could not parse model output. Raw output: {}", attempt, raw);
            }
        }
        throw last != null ? last : LlmException.failed(
                "The model did not return any recipes. Try a larger model or different ingredients.", null);
    }

    List<RecipeDto> parse(String raw) {
        String json = extractJson(raw);
        try {
            JsonNode root = mapper.readTree(json);
            JsonNode list = root;
            if (root.isObject()) {
                list = root.has("recipes") ? root.get("recipes") : null;
                if (list == null) {
                    // Some models return a single recipe object instead of a list.
                    list = mapper.createArrayNode().add(root);
                }
            }
            return mapper.readValue(mapper.treeAsTokens(list), new TypeReference<List<RecipeDto>>() {});
        } catch (java.io.IOException e) {
            throw LlmException.failed(
                    "The model returned recipes in an unreadable format. Try again, or use a larger model "
                            + "(see LLM_MODEL in .env).", e);
        }
    }

    /** Models sometimes wrap JSON in code fences or add a sentence around it. */
    static String extractJson(String raw) {
        if (raw == null) return "[]";
        String s = raw.trim();
        int obj = s.indexOf('{');
        int arr = s.indexOf('[');
        int start;
        char close;
        if (obj >= 0 && (arr < 0 || obj < arr)) {
            start = obj;
            close = '}';
        } else if (arr >= 0) {
            start = arr;
            close = ']';
        } else {
            return s;
        }
        int end = s.lastIndexOf(close);
        return end > start ? s.substring(start, end + 1) : s;
    }

    public Map<String, Object> status(LlmProvider provider) {
        return Map.of("provider", provider.name(), "configured", provider.isConfigured());
    }
}
