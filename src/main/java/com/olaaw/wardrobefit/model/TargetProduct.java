package com.olaaw.wardrobefit.model;

import java.util.Objects;

/**
 * Target store product for which the engine recommends a size.
 */
public record TargetProduct(
        String brand,
        String name,
        GarmentCategory category,
        GarmentCut cut,
        FabricStretch stretch
) {
    public TargetProduct {
        if (brand == null || brand.isBlank()) {
            throw new IllegalArgumentException("Brand cannot be blank");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Product name cannot be blank");
        }
        Objects.requireNonNull(category, "Category cannot be null");
        Objects.requireNonNull(cut, "Cut cannot be null");
        Objects.requireNonNull(stretch, "Stretch cannot be null");
        brand = brand.trim();
        name = name.trim();
    }
}
