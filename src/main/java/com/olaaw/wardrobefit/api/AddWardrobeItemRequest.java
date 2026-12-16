package com.olaaw.wardrobefit.api;

import com.olaaw.wardrobefit.model.FabricStretch;
import com.olaaw.wardrobefit.model.FabricType;
import com.olaaw.wardrobefit.model.FitArea;
import com.olaaw.wardrobefit.model.FitFeedback;
import com.olaaw.wardrobefit.model.GarmentCategory;
import com.olaaw.wardrobefit.model.GarmentLength;
import com.olaaw.wardrobefit.model.GarmentSilhouette;
import com.olaaw.wardrobefit.model.StandardSize;
import com.olaaw.wardrobefit.model.TrouserFit;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AddWardrobeItemRequest(
        @NotBlank(message = "Brand is required") String brand,
        @NotNull(message = "Category is required") GarmentCategory category,
        @NotNull(message = "Size is required") StandardSize size,
        @NotNull(message = "Fit feedback is required") FitFeedback fitFeedback,
        FitArea fitArea,
        Boolean returnedDueToFit,
        TrouserFit trouserFit,
        GarmentSilhouette silhouette,
        FabricStretch stretch,
        GarmentLength length,
        FabricType fabricType
) {
}
