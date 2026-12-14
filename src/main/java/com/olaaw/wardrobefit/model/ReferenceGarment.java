package com.olaaw.wardrobefit.model;

import java.util.Objects;

/**
 * A garment already owned by the user, used as a calibration reference.
 */
public record ReferenceGarment(
        String brand,
        GarmentCategory category,
        StandardSize size,
        FitFeedback fitFeedback
) {
    public ReferenceGarment {
        if (brand == null || brand.isBlank()) {
            throw new IllegalArgumentException("Brand cannot be blank");
        }
        Objects.requireNonNull(category, "Category cannot be null");
        Objects.requireNonNull(size, "Size cannot be null");
        Objects.requireNonNull(fitFeedback, "Fit feedback cannot be null");
        brand = brand.trim();
    }

    public double effectiveSizeRank() {
        return size.getRank() + fitFeedback.getSizeOffset();
    }
}
