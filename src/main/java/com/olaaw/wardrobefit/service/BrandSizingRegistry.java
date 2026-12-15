package com.olaaw.wardrobefit.service;

import java.util.LinkedHashMap;
import java.util.List;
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
            Map.entry("MEDICINE", 0.0),
            Map.entry("LEVI'S", 0.0),
            Map.entry("NIKE", -0.05),
            Map.entry("ADIDAS", -0.05),
            Map.entry("TOMMY HILFIGER", -0.10),
            Map.entry("RALPH LAUREN", -0.05),
            Map.entry("JACK & JONES", 0.05),
            Map.entry("VISTULA", 0.05),
            Map.entry("BYTOM", 0.0),
            Map.entry("LANCERTO", 0.05)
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

    /**
     * Returns all known brand names formatted for UI display and sorted alphabetically.
     */
    public List<String> getKnownBrands() {
        return brandOffsets.keySet().stream()
                .map(BrandSizingRegistry::formatBrandName)
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }

    /**
     * Returns formatted brand names mapped to their sizing offsets for UI cross-brand previews.
     */
    public Map<String, Double> getBrandOffsets() {
        Map<String, Double> result = new LinkedHashMap<>();
        brandOffsets.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(String.CASE_INSENSITIVE_ORDER))
                .forEach(entry -> result.put(formatBrandName(entry.getKey()), entry.getValue()));
        return Map.copyOf(result);
    }

    private static String formatBrandName(String raw) {
        StringBuilder sb = new StringBuilder(raw.length());
        boolean capitalizeNext = true;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (Character.isLetter(c)) {
                sb.append(capitalizeNext ? Character.toUpperCase(c) : Character.toLowerCase(c));
                capitalizeNext = false;
            } else {
                sb.append(c);
                capitalizeNext = (c == ' ' || c == '&' || c == '-');
            }
        }
        return sb.toString();
    }

    private String normalize(String brand) {
        return brand.trim().toUpperCase(Locale.ROOT);
    }
}
