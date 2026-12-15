package com.olaaw.wardrobefit.api;

import com.olaaw.wardrobefit.model.FitArea;
import com.olaaw.wardrobefit.model.FitFeedback;
import jakarta.validation.constraints.NotNull;

/**
 * Request body for updating the fit feedback (and optional fit area) of an existing wardrobe item.
 */
public record UpdateWardrobeItemRequest(
        @NotNull(message = "Fit feedback is required")
        FitFeedback fitFeedback,
        FitArea fitArea,
        Boolean returnedDueToFit
) {
}
