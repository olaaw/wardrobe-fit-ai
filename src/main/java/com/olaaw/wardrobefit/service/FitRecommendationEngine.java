package com.olaaw.wardrobefit.service;

import com.olaaw.wardrobefit.model.ConfidenceLevel;
import com.olaaw.wardrobefit.model.FabricStretch;
import com.olaaw.wardrobefit.model.FitPreference;
import com.olaaw.wardrobefit.model.FitRecommendation;
import com.olaaw.wardrobefit.model.GarmentCut;
import com.olaaw.wardrobefit.model.ReferenceGarment;
import com.olaaw.wardrobefit.model.StandardSize;
import com.olaaw.wardrobefit.model.TargetProduct;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Core sizing engine that predicts clothing size from existing wardrobe items
 * without requiring body measurements, returning an explicit confidence score and risk notes.
 */
public class FitRecommendationEngine {

    private static final int BASE_CONFIDENCE = 92;
    private static final int MIN_CONFIDENCE = 35;
    private static final int MAX_CONFIDENCE = 95;
    private static final double BORDERLINE_THRESHOLD = 0.25;

    private final BrandSizingRegistry brandRegistry;

    public FitRecommendationEngine(BrandSizingRegistry brandRegistry) {
        this.brandRegistry = Objects.requireNonNull(brandRegistry, "Brand registry cannot be null");
    }

    public FitRecommendation recommend(
            List<ReferenceGarment> wardrobe,
            FitPreference preference,
            TargetProduct target
    ) {
        if (wardrobe == null || wardrobe.isEmpty()) {
            throw new IllegalArgumentException("At least one reference garment is required");
        }
        Objects.requireNonNull(preference, "Fit preference cannot be null");
        Objects.requireNonNull(target, "Target product cannot be null");

        double baselineRank = calculateWeightedBaseline(wardrobe, target);
        double targetBrandOffset = brandRegistry.getBrandOffset(target.brand());

        double adjustedRank = baselineRank
                + targetBrandOffset
                + target.cut().getCutOffset()
                + target.stretch().getStretchOffset()
                + preference.getPreferenceOffset();

        int roundedRank = (int) Math.round(adjustedRank);
        StandardSize recommendedSize = StandardSize.fromRank(roundedRank);
        StandardSize alternativeSize = resolveAlternativeSize(adjustedRank, recommendedSize);

        int confidencePercent = calculateConfidence(wardrobe, target, adjustedRank, recommendedSize);
        List<String> riskNotes = buildRiskNotes(wardrobe, target, recommendedSize, alternativeSize);

        return new FitRecommendation(
                recommendedSize,
                alternativeSize,
                confidencePercent,
                ConfidenceLevel.fromPercent(confidencePercent),
                riskNotes
        );
    }

    private double calculateWeightedBaseline(List<ReferenceGarment> wardrobe, TargetProduct target) {
        double weightedSum = 0.0;
        double totalWeight = 0.0;

        for (ReferenceGarment garment : wardrobe) {
            double weight = 1.0;
            if (garment.category() == target.category()) {
                weight += 1.0;
            }
            if (garment.brand().equalsIgnoreCase(target.brand())) {
                weight += 1.0;
            }

            // Normalize reference garment to universal baseline by removing its brand's sizing bias.
            double normalizedRank = garment.effectiveSizeRank() - brandRegistry.getBrandOffset(garment.brand());
            weightedSum += normalizedRank * weight;
            totalWeight += weight;
        }

        return weightedSum / totalWeight;
    }

    private StandardSize resolveAlternativeSize(double adjustedRank, StandardSize recommendedSize) {
        double distanceFromRecommended = adjustedRank - recommendedSize.getRank();
        if (Math.abs(distanceFromRecommended) < BORDERLINE_THRESHOLD) {
            return null;
        }
        int step = distanceFromRecommended > 0 ? 1 : -1;
        StandardSize candidate = recommendedSize.shift(step);
        return candidate == recommendedSize ? null : candidate;
    }

    private int calculateConfidence(
            List<ReferenceGarment> wardrobe,
            TargetProduct target,
            double adjustedRank,
            StandardSize recommendedSize
    ) {
        int confidence = BASE_CONFIDENCE;

        if (wardrobe.size() == 1) {
            confidence -= 15;
        } else if (wardrobe.size() == 2) {
            confidence -= 7;
        }

        boolean hasSameCategory = wardrobe.stream()
                .anyMatch(garment -> garment.category() == target.category());
        if (!hasSameCategory) {
            confidence -= 10;
        }

        if (!brandRegistry.isKnownBrand(target.brand())) {
            confidence -= 10;
        }

        confidence -= target.stretch().getUncertaintyPenalty();

        if (Math.abs(adjustedRank - recommendedSize.getRank()) >= BORDERLINE_THRESHOLD) {
            confidence -= 10;
        }

        if (hasHighWardrobeVariance(wardrobe)) {
            confidence -= 10;
        }

        return Math.clamp(confidence, MIN_CONFIDENCE, MAX_CONFIDENCE);
    }

    private boolean hasHighWardrobeVariance(List<ReferenceGarment> wardrobe) {
        if (wardrobe.size() < 2) {
            return false;
        }
        double min = wardrobe.stream().mapToDouble(ReferenceGarment::effectiveSizeRank).min().orElse(0.0);
        double max = wardrobe.stream().mapToDouble(ReferenceGarment::effectiveSizeRank).max().orElse(0.0);
        return (max - min) >= 1.5;
    }

    private List<String> buildRiskNotes(
            List<ReferenceGarment> wardrobe,
            TargetProduct target,
            StandardSize recommendedSize,
            StandardSize alternativeSize
    ) {
        List<String> notes = new ArrayList<>();

        if (target.stretch() == FabricStretch.NONE && target.cut() == GarmentCut.SLIM) {
            notes.add("Brak elastanu i dopasowany krój (SLIM) — w newralgicznych miejscach może być na styk.");
        } else if (target.stretch() == FabricStretch.NONE) {
            notes.add("Sztywny materiał bez elastanu — mniejsza tolerancja na różnice w wymiarach.");
        }

        if (!brandRegistry.isKnownBrand(target.brand())) {
            notes.add("Nieznana marka (" + target.brand() + ") — brak kalibracji rozmiarówki dla tego sklepu.");
        }

        boolean hasSameCategory = wardrobe.stream()
                .anyMatch(garment -> garment.category() == target.category());
        if (!hasSameCategory) {
            notes.add("Brak ubrań z tej samej kategorii (" + target.category() + ") w Twojej szafie referencyjnej.");
        }

        if (wardrobe.size() < 3) {
            notes.add("Mała liczba ubrań w profilu — dodaj jeszcze 1–2 sztuki, aby zmniejszyć margines błędu.");
        }

        if (alternativeSize != null) {
            notes.add("Wynik na granicy rozmiarów: główny wybór to " + recommendedSize
                    + ", ale rozważ też " + alternativeSize + ".");
        }

        return notes;
    }
}
