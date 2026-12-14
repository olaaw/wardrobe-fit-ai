package com.olaaw.wardrobefit.service;

import java.util.Locale;
import java.util.Map;

/**
 * Holds relative sizing offsets for known clothing brands.
 * Positive offset means the brand runs smaller than standard (requires sizing up);
 * negative offset means the brand runs larger than standard.
 */
public class BrandSizingRegistry {

    private static final Map<String, Double> DEFAULT_OFFSETS = Map.of(
            "MOHITO", 0.0,
            "RESERVED", 0.0,
            "ZARA", 0.25,
            "MANGO", 0.15,
            "H&M", -0.20,
            "HOUSE", -0.10,
            "CROPP", -0.10
    );

    private final Map<String, Double> brandOffsets;

    public BrandSizingRegistry() {
        this(DEFAULT_OFFSETS);
    }

    public BrandSizingRegistry(Map<String, Double> brandOffsets) {
        this.brandOffsets = Map.copyOf(brandOffsets);
    }

    public boolean isKnownBrand(String brand) {
        return brand != null && brandOffsets.containsKey(normalize(brand));
    }

    public double getBrandOffset(String brand) {
        if (brand == null) {
            return 0.0;
        }
        return brandOffsets.getOrDefault(normalize(brand), 0.0);
    }

    private String normalize(String brand) {
        return brand.trim().toUpperCase(Locale.ROOT);
    }
}
