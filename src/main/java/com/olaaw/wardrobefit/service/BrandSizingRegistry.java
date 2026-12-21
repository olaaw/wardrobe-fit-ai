package com.olaaw.wardrobefit.service;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Holds relative sizing offsets for known clothing brands and supports dynamic
 * global calibration from anonymized community fit/return signals.
 * Positive offset means the brand runs smaller than standard (requires sizing up);
 * negative offset means the brand runs larger than standard.
 */
public class BrandSizingRegistry {

    public static final int MIN_GLOBAL_SIGNALS = 3;
    public static final double PRIOR_WEIGHT = 6.0;
    public static final double MAX_LEARNED_DELTA = 0.35;
    public static final double MAX_TOTAL_OFFSET = 0.60;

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
    private volatile Map<String, BrandCalibrationEntry> learnedCalibration = Map.of();

    public BrandSizingRegistry() {
        this(DEFAULT_OFFSETS);
    }

    public BrandSizingRegistry(Map<String, Double> brandOffsets) {
        this.brandOffsets = Map.copyOf(brandOffsets);
    }

    public record BrandCalibrationEntry(
            String brand,
            int signalsCount,
            int returnsCount,
            double learnedDelta
    ) {
    }

    /**
     * Computes Bayesian-shrunk global calibration deltas from anonymized fit signals.
     * Matches the Postgres trigger and PWA engine formula 1:1.
     */
    public static Map<String, BrandCalibrationEntry> computeGlobalCalibration(List<BrandCalibrationSignal> signals) {
        if (signals == null || signals.isEmpty()) {
            return Map.of();
        }
        Map<String, Accumulator> accByBrand = new HashMap<>();
        for (BrandCalibrationSignal signal : signals) {
            if (signal == null || signal.brand() == null || signal.outcome() == null) {
                continue;
            }
            String key = normalizeKey(signal.brand());
            if (key.isEmpty() || "UNKNOWN".equals(key)) {
                continue;
            }
            double score;
            switch (signal.outcome().trim().toUpperCase(Locale.ROOT)) {
                case "ZA_CIASNE" -> score = 1.0;
                case "ZA_LUZNE" -> score = -1.0;
                case "PASUJE" -> score = 0.0;
                default -> {
                    continue;
                }
            }
            double weight = signal.returned() ? 1.5 : 1.0;
            Accumulator acc = accByBrand.computeIfAbsent(key, k -> new Accumulator());
            acc.signalsCount++;
            if (signal.returned()) {
                acc.returnsCount++;
            }
            acc.weightedScoreSum += score * weight;
            acc.totalWeight += weight;
        }

        Map<String, BrandCalibrationEntry> result = new LinkedHashMap<>();
        accByBrand.entrySet().stream()
                .filter(e -> e.getValue().signalsCount >= MIN_GLOBAL_SIGNALS)
                .sorted(Map.Entry.comparingByKey(String.CASE_INSENSITIVE_ORDER))
                .forEach(entry -> {
                    String key = entry.getKey();
                    Accumulator acc = entry.getValue();
                    double rawDelta = acc.weightedScoreSum / (acc.totalWeight + PRIOR_WEIGHT);
                    double clampedDelta = round2(Math.max(-MAX_LEARNED_DELTA, Math.min(MAX_LEARNED_DELTA, rawDelta)));
                    result.put(key, new BrandCalibrationEntry(
                            formatBrandName(key),
                            acc.signalsCount,
                            acc.returnsCount,
                            clampedDelta
                    ));
                });
        return Map.copyOf(result);
    }

    public void applyGlobalCalibration(List<BrandCalibrationSignal> signals) {
        this.learnedCalibration = computeGlobalCalibration(signals);
    }

    public void applyGlobalCalibrationEntries(Map<String, BrandCalibrationEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            this.learnedCalibration = Map.of();
            return;
        }
        Map<String, BrandCalibrationEntry> normalized = new LinkedHashMap<>();
        for (Map.Entry<String, BrandCalibrationEntry> e : entries.entrySet()) {
            if (e.getKey() == null || e.getValue() == null) continue;
            String key = normalizeKey(e.getKey());
            if (key.isEmpty() || "UNKNOWN".equals(key)) continue;
            BrandCalibrationEntry val = e.getValue();
            if (val.signalsCount() < MIN_GLOBAL_SIGNALS) continue;
            double clamped = round2(Math.max(-MAX_LEARNED_DELTA, Math.min(MAX_LEARNED_DELTA, val.learnedDelta())));
            normalized.put(key, new BrandCalibrationEntry(
                    formatBrandName(key),
                    val.signalsCount(),
                    val.returnsCount(),
                    clamped
            ));
        }
        this.learnedCalibration = Map.copyOf(normalized);
    }

    public boolean isKnownBrand(String brand) {
        if (brand == null) {
            return false;
        }
        String key = normalizeKey(brand);
        return brandOffsets.containsKey(key) || learnedCalibration.containsKey(key);
    }

    public double getBaseBrandOffset(String brand) {
        if (brand == null) {
            return 0.0;
        }
        return brandOffsets.getOrDefault(normalizeKey(brand), 0.0);
    }

    public double getLearnedDelta(String brand) {
        if (brand == null) {
            return 0.0;
        }
        BrandCalibrationEntry entry = learnedCalibration.get(normalizeKey(brand));
        return entry != null ? entry.learnedDelta() : 0.0;
    }

    public double getBrandOffset(String brand) {
        if (brand == null) {
            return 0.0;
        }
        String key = normalizeKey(brand);
        double base = brandOffsets.getOrDefault(key, 0.0);
        BrandCalibrationEntry learned = learnedCalibration.get(key);
        if (learned == null) {
            return base;
        }
        return round2(Math.max(-MAX_TOTAL_OFFSET, Math.min(MAX_TOTAL_OFFSET, base + learned.learnedDelta())));
    }

    public Map<String, BrandCalibrationEntry> getGlobalCalibrationSummary() {
        return learnedCalibration;
    }

    /**
     * Returns all known brand names (default + globally calibrated) formatted for UI display.
     */
    public List<String> getKnownBrands() {
        Set<String> allKeys = new LinkedHashSet<>(brandOffsets.keySet());
        allKeys.addAll(learnedCalibration.keySet());
        return allKeys.stream()
                .map(BrandSizingRegistry::formatBrandName)
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }

    /**
     * Returns formatted brand names mapped to their effective (base + learned) sizing offsets.
     */
    public Map<String, Double> getBrandOffsets() {
        Set<String> allKeys = new LinkedHashSet<>(brandOffsets.keySet());
        allKeys.addAll(learnedCalibration.keySet());
        Map<String, Double> result = new LinkedHashMap<>();
        allKeys.stream()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .forEach(key -> result.put(formatBrandName(key), getBrandOffset(key)));
        return Map.copyOf(result);
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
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

    private static String normalizeKey(String brand) {
        return brand.trim().toUpperCase(Locale.ROOT);
    }

    private static final class Accumulator {
        int signalsCount = 0;
        int returnsCount = 0;
        double weightedScoreSum = 0.0;
        double totalWeight = 0.0;
    }
}
