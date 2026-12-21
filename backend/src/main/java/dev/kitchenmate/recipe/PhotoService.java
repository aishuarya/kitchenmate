package dev.kitchenmate.recipe;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.kitchenmate.llm.LlmException;
import dev.kitchenmate.llm.LlmProvider;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PhotoService {

    private static final Logger log = LoggerFactory.getLogger(PhotoService.class);
    private static final Set<String> MEDIA_TYPES = Set.of("image/jpeg", "image/png", "image/webp", "image/gif");

    private static final String SYSTEM_PROMPT = """
            You identify food ingredients in photos of a fridge, pantry, counter or grocery haul.
            Respond with ONLY a JSON object, no prose and no markdown fences, in exactly this shape:
            {"ingredients": ["tomato", "eggs", "cheddar cheese"]}
            List only edible ingredients you can actually see. Use short, lowercase, common names.
            Skip packaging, utensils and anything you are unsure about. List at most 25 items.
            If you see no food, return {"ingredients": []}.
            """;

    private final LlmProvider llm;
    private final ObjectMapper mapper;

    public PhotoService(LlmProvider llm, ObjectMapper mapper) {
        this.llm = llm;
        this.mapper = mapper;
    }

    public List<String> detectIngredients(PhotoRequest request) {
        String mediaType = request.mediaType() == null ? "image/jpeg" : request.mediaType().trim().toLowerCase();
        if (!MEDIA_TYPES.contains(mediaType)) {
            throw LlmException.failed("Unsupported image type. Please use a JPEG, PNG or WebP photo.", null);
        }
        String base64 = stripDataUrlPrefix(request.image());
        String raw = llm.describeImage(SYSTEM_PROMPT, "What ingredients do you see in this photo?", base64, mediaType);
        try {
            return parse(raw);
        } catch (LlmException e) {
            log.warn("Could not parse ingredient list from the model. Raw output: {}", raw);
            throw e;
        }
    }

    List<String> parse(String raw) {
        try {
            JsonNode root = mapper.readTree(RecipeService.extractJson(raw));
            JsonNode list = root.isObject() ? root.path("ingredients") : root;
            if (!list.isArray()) {
                throw LlmException.failed("The model could not read the ingredients from that photo. Try another photo.", null);
            }
            Set<String> seen = new LinkedHashSet<>();
            for (JsonNode item : list) {
                String name = item.asText("").trim().toLowerCase();
                if (!name.isEmpty() && name.length() <= 60) seen.add(name);
                if (seen.size() >= 25) break;
            }
            return new ArrayList<>(seen);
        } catch (java.io.IOException e) {
            throw LlmException.failed(
                    "The model returned an unreadable ingredient list. Try again, or use a larger vision model.", e);
        }
    }

    static String stripDataUrlPrefix(String image) {
        int comma = image.indexOf(',');
        return image.startsWith("data:") && comma > 0 ? image.substring(comma + 1) : image;
    }
}
