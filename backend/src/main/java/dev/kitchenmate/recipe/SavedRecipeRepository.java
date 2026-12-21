package dev.kitchenmate.recipe;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SavedRecipeRepository extends JpaRepository<SavedRecipe, Long> {

    List<SavedRecipe> findAllByOrderByCreatedAtDesc();
}
