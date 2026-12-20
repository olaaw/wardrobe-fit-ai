package com.olaaw.wardrobefit.model;

import java.util.Objects;

/**
 * A garment already owned by the user, used as a calibration reference.
 */
public record ReferenceGarment(
        String brand,
        GarmentCategory category,
        StandardSize size,
        FitFeedback fitFeedback,
        FitArea fitArea,
        TrouserFit trouserFit,
        GarmentSilhouette silhouette,
        FabricStretch stretch,
        GarmentLength length
) {
    public ReferenceGarment(String brand, GarmentCategory category, StandardSize size, FitFeedback fitFeedback) {
        this(brand, category, size, fitFeedback, FitArea.GENERAL, null, null, null, null);
    }

    public ReferenceGarment(
            String brand,
            GarmentCategory category,
            StandardSize size,
            FitFeedback fitFeedback,
            FitArea fitArea
    ) {
        this(brand, category, size, fitFeedback, fitArea, null, null, null, null);
    }

    public ReferenceGarment(
            String brand,
            GarmentCategory category,
            StandardSize size,
            FitFeedback fitFeedback,
            FitArea fitArea,
            TrouserFit trouserFit
    ) {
        this(brand, category, size, fitFeedback, fitArea, trouserFit, null, null, null);
    }

    public ReferenceGarment {
        if (brand == null || brand.isBlank()) {
            throw new IllegalArgumentException("Brand cannot be blank");
        }
        Objects.requireNonNull(category, "Category cannot be null");
        Objects.requireNonNull(size, "Size cannot be null");
        Objects.requireNonNull(fitFeedback, "Fit feedback cannot be null");
        fitArea = fitArea != null ? fitArea : FitArea.GENERAL;
        if (category != GarmentCategory.TROUSERS) {
            trouserFit = null;
        }
        brand = brand.trim();
    }

    public double effectiveSizeRank() {
        if (fitArea == FitArea.LENGTH) {
            return size.getRank();
        }
        return size.getRank() + fitFeedback.getSizeOffset();
    }
}
