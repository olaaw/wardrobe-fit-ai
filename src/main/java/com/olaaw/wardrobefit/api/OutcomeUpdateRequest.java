package com.olaaw.wardrobefit.api;

import jakarta.validation.constraints.NotBlank;

public record OutcomeUpdateRequest(
        @NotBlank(message = "Outcome cannot be blank") String outcome
) {
}
