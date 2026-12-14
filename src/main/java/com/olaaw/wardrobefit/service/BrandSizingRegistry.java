package com.olaaw.wardrobefit.service;

import java.util.Locale;
import java.util.Map;

/**
 * Holds relative sizing offsets for known clothing brands.
 * Positive offset means the brand runs smaller than standard (requires sizing up);
 * negative offset means the brand runs larger than standard.
 */
public class BrandSizingRegistry {

    private static final Map<String, Double> DEFAULT_OFFSETS = Map.ofEntries(
            Map.entry("MOHITO", 0.0),
            Map.entry("RESERVED", 0.0),
            Map.entry("ZARA", 0.25),
            Map.entry("MANGO", 0.15),
            Map.entry("STRADIVARIUS", 0.20),
            Map.entry("BERSHKA", 0.25),
            Map.entry("PULL&BEAR", 0.10),
            Map.entry("SINSAY", -0.05),
            Map.entry("H&M", -0.20),
            Map.entry("HOUSE", -0.10),
            Map.entry("CROPP", -0.10),
            Map.entry("MASSIMO DUTTI", 0.10),
            Map.entry("MEDICINE", 0.0)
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
