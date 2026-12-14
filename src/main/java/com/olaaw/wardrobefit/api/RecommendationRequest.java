package com.olaaw.wardrobefit.api;

import com.olaaw.wardrobefit.model.FabricStretch;
import com.olaaw.wardrobefit.model.FitPreference;
import com.olaaw.wardrobefit.model.GarmentCategory;
import com.olaaw.wardrobefit.model.GarmentCut;
import com.olaaw.wardrobefit.model.GarmentSilhouette;

/**
 * Request supporting either raw store product text (parsed automatically)
 * or explicit structured product attributes.
 */
public record RecommendationRequest(
        String rawDescription,
        String brand,
        String name,
        GarmentCategory category,
        GarmentCut cut,
        FabricStretch stretch,
        GarmentSilhouette silhouette,
        Integer modelHeightCm,
        FitPreference preference
) {
}
