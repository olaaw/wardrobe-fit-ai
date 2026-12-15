package com.olaaw.wardrobefit.api;

import jakarta.validation.constraints.NotBlank;

/**
 * Request body for bulk-importing wardrobe items from pasted order/receipt text.
 */
public record ImportWardrobeRequest(
        @NotBlank(message = "Order text is required")
        String rawText
) {
}
