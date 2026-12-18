package com.olaaw.wardrobefit.model;

import java.util.Objects;

/**
 * Target store product for which the engine recommends a size, style match, and optional color advice.
 */
public record TargetProduct(
        String brand,
        String name,
        GarmentCategory category,
        GarmentCut cut,
        FabricStretch stretch,
        GarmentSilhouette silhouette,
        Integer modelHeightCm,
        String color
) {
    public TargetProduct(
            String brand,
            String name,
            GarmentCategory category,
            GarmentCut cut,
            FabricStretch stretch
    ) {
        this(brand, name, category, cut, stretch, defaultSilhouetteFor(cut), null, null);
    }

    public TargetProduct(
            String brand,
            String name,
            GarmentCategory category,
            GarmentCut cut,
            FabricStretch stretch,
            GarmentSilhouette silhouette,
            Integer modelHeightCm
    ) {
        this(brand, name, category, cut, stretch, silhouette, modelHeightCm, null);
    }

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
        silhouette = silhouette != null ? silhouette : defaultSilhouetteFor(cut);
        if (modelHeightCm != null && (modelHeightCm < 140 || modelHeightCm > 210)) {
            modelHeightCm = null;
        }
        brand = brand.trim();
        name = name.trim();
        color = (color == null || color.isBlank()) ? null : color.trim();
    }

    private static GarmentSilhouette defaultSilhouetteFor(GarmentCut cut) {
        return switch (cut) {
            case SLIM -> GarmentSilhouette.FITTED_PENCIL;
            case REGULAR -> GarmentSilhouette.STRAIGHT;
            case OVERSIZE -> GarmentSilhouette.OVERSIZE;
        };
    }
}
