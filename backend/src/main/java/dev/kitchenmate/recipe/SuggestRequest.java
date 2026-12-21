package dev.kitchenmate.recipe;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record SuggestRequest(
        @NotEmpty @Size(max = 60) List<String> ingredients,
        @Size(max = 200) String dietary,
        @Min(1) @Max(6) Integer count) {
}
