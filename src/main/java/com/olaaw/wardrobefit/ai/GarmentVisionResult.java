package com.olaaw.wardrobefit.ai;

import com.olaaw.wardrobefit.model.FabricStretch;
import com.olaaw.wardrobefit.model.GarmentCategory;
import com.olaaw.wardrobefit.model.GarmentCut;
import com.olaaw.wardrobefit.model.GarmentSilhouette;
import com.olaaw.wardrobefit.model.StandardSize;

/**
 * Result of analyzing a clothing tag photo or store product screenshot.
 */
public record GarmentVisionResult(
        String brand,
        String name,
        GarmentCategory category,
        StandardSize size,
        GarmentCut cut,
        FabricStretch stretch,
        GarmentSilhouette silhouette,
        String color,
        String materialNote,
        String analysisMode
) {
    public GarmentVisionResult(
            String brand,
            String name,
            GarmentCategory category,
            StandardSize size,
            GarmentCut cut,
            FabricStretch stretch,
            String materialNote,
            String analysisMode
    ) {
        this(brand, name, category, size, cut, stretch, null, null, materialNote, analysisMode);
    }
}
