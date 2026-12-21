package dev.kitchenmate.recipe;

import java.util.List;

public record RecipeDto(
        String title,
        String imageQuery,
        String description,
        Integer prepMinutes,
        Integer cookMinutes,
        Integer servings,
        List<String> ingredients,
        List<String> missingIngredients,
        List<String> steps) {
}
