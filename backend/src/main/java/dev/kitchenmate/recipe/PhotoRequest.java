package dev.kitchenmate.recipe;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** A base64-encoded photo (without the "data:" prefix). The UI sends a resized JPEG. */
public record PhotoRequest(
        @NotBlank @Size(max = 8_000_000) String image,
        String mediaType) {
}
