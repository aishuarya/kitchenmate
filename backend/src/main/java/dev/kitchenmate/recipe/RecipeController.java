package dev.kitchenmate.recipe;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.kitchenmate.llm.LlmProvider;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class RecipeController {

    private final RecipeService service;
    private final PhotoService photoService;
    private final SavedRecipeRepository repository;
    private final LlmProvider llm;
    private final ObjectMapper mapper;

    public RecipeController(RecipeService service, PhotoService photoService, SavedRecipeRepository repository,
                            LlmProvider llm, ObjectMapper mapper) {
        this.service = service;
        this.photoService = photoService;
        this.repository = repository;
        this.llm = llm;
        this.mapper = mapper;
    }

    @PostMapping("/ingredients/from-photo")
    public Map<String, Object> fromPhoto(@Valid @RequestBody PhotoRequest request) {
        return Map.of("ingredients", photoService.detectIngredients(request));
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        return service.status(llm);
    }

    @PostMapping("/recipes/suggest")
    public List<RecipeDto> suggest(@Valid @RequestBody SuggestRequest request) {
        return service.suggest(request);
    }

    @GetMapping("/recipes")
    public List<Map<String, Object>> saved() throws JsonProcessingException {
        List<Map<String, Object>> out = new java.util.ArrayList<>();
        for (SavedRecipe saved : repository.findAllByOrderByCreatedAtDesc()) {
            out.add(Map.of("id", saved.getId(), "recipe", mapper.readValue(saved.getPayload(), RecipeDto.class)));
        }
        return out;
    }

    @PostMapping("/recipes")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> save(@RequestBody RecipeDto recipe) throws JsonProcessingException {
        SavedRecipe saved = repository.save(new SavedRecipe(recipe.title(), mapper.writeValueAsString(recipe)));
        return Map.of("id", saved.getId());
    }

    @DeleteMapping("/recipes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        repository.deleteById(id);
    }
}
