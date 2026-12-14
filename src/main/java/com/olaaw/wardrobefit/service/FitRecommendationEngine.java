package com.olaaw.wardrobefit.service;

import com.olaaw.wardrobefit.model.ConfidenceLevel;
import com.olaaw.wardrobefit.model.FabricStretch;
import com.olaaw.wardrobefit.model.FitArea;
import com.olaaw.wardrobefit.model.FitFeedback;
import com.olaaw.wardrobefit.model.FitPreference;
import com.olaaw.wardrobefit.model.FitRecommendation;
import com.olaaw.wardrobefit.model.GarmentCut;
import com.olaaw.wardrobefit.model.ReferenceGarment;
import com.olaaw.wardrobefit.model.StandardSize;
import com.olaaw.wardrobefit.model.TargetProduct;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Core sizing engine that predicts clothing size from existing wardrobe items
 * and past fit outcomes without requiring body measurements, returning clear
 * comfort comparisons and targeted risk notes.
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
        return recommend(wardrobe, List.of(), preference, target);
    }

    public FitRecommendation recommend(
            List<ReferenceGarment> wardrobe,
            List<ReferenceGarment> learnedHistory,
            FitPreference preference,
            TargetProduct target
    ) {
        if (wardrobe == null || wardrobe.isEmpty()) {
            throw new IllegalArgumentException("At least one reference garment is required");
        }
        Objects.requireNonNull(preference, "Fit preference cannot be null");
        Objects.requireNonNull(target, "Target product cannot be null");
        List<ReferenceGarment> historySignals = learnedHistory == null ? List.of() : learnedHistory;

        double baselineRank = calculateWeightedBaseline(wardrobe, historySignals, target);
        double targetBrandOffset = brandRegistry.getBrandOffset(target.brand());

        double adjustedRank = baselineRank
                + targetBrandOffset
                + target.cut().getCutOffset()
                + target.stretch().getStretchOffset()
                + preference.getPreferenceOffset();

        int roundedRank = (int) Math.round(adjustedRank);
        StandardSize recommendedSize = StandardSize.fromRank(roundedRank);
        StandardSize alternativeSize = resolveAlternativeSize(adjustedRank, recommendedSize);

        int confidencePercent = calculateConfidence(wardrobe, historySignals, target, adjustedRank, recommendedSize);
        String tightAreaHint = findTightAreaHint(wardrobe);

        String primaryFitDescription = buildPrimaryFitDescription(
                recommendedSize, alternativeSize, target, tightAreaHint
        );
        String alternativeFitDescription = buildAlternativeFitDescription(
                recommendedSize, alternativeSize, target, tightAreaHint
        );
        List<String> riskNotes = buildRiskNotes(wardrobe, historySignals, target, tightAreaHint);

        return new FitRecommendation(
                recommendedSize,
                alternativeSize,
                confidencePercent,
                ConfidenceLevel.fromPercent(confidencePercent),
                primaryFitDescription,
                alternativeFitDescription,
                riskNotes
        );
    }

    private double calculateWeightedBaseline(
            List<ReferenceGarment> wardrobe,
            List<ReferenceGarment> historySignals,
            TargetProduct target
    ) {
        double weightedSum = 0.0;
        double totalWeight = 0.0;

        for (ReferenceGarment garment : wardrobe) {
            double weight = computeWeight(garment, target, 1.0);
            double normalizedRank = garment.effectiveSizeRank() - brandRegistry.getBrandOffset(garment.brand());
            weightedSum += normalizedRank * weight;
            totalWeight += weight;
        }

        // Confirmed past outcomes carry slightly higher calibration weight.
        for (ReferenceGarment historical : historySignals) {
            double weight = computeWeight(historical, target, 1.3);
            double normalizedRank = historical.effectiveSizeRank() - brandRegistry.getBrandOffset(historical.brand());
            weightedSum += normalizedRank * weight;
            totalWeight += weight;
        }

        return weightedSum / totalWeight;
    }

    private double computeWeight(ReferenceGarment garment, TargetProduct target, double baseWeight) {
        double weight = baseWeight;
        if (garment.category() == target.category()) {
            weight += 1.0;
        }
        if (garment.brand().equalsIgnoreCase(target.brand())) {
            weight += 1.0;
        }
        return weight;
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
            List<ReferenceGarment> historySignals,
            TargetProduct target,
            double adjustedRank,
            StandardSize recommendedSize
    ) {
        int confidence = BASE_CONFIDENCE;
        int totalSamples = wardrobe.size() + historySignals.size();

        if (totalSamples == 1) {
            confidence -= 15;
        } else if (totalSamples == 2) {
            confidence -= 7;
        }

        boolean hasSameCategory = wardrobe.stream().anyMatch(g -> g.category() == target.category())
                || historySignals.stream().anyMatch(g -> g.category() == target.category());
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

        if (!historySignals.isEmpty()) {
            confidence += Math.min(6, historySignals.size() * 2);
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

    private String findTightAreaHint(List<ReferenceGarment> wardrobe) {
        return wardrobe.stream()
                .filter(g -> g.fitFeedback() == FitFeedback.TOO_TIGHT || g.fitFeedback() == FitFeedback.SLIGHTLY_TIGHT)
                .map(ReferenceGarment::fitArea)
                .filter(area -> area != null && area != FitArea.GENERAL)
                .map(FitArea::getPolishLabel)
                .distinct()
                .collect(Collectors.joining(", "));
    }

    private String buildPrimaryFitDescription(
            StandardSize recommendedSize,
            StandardSize alternativeSize,
            TargetProduct target,
            String tightAreaHint
    ) {
        String label = recommendedSize.displayLabel();
        if (alternativeSize == null) {
            return label + ": pewne, komfortowe dopasowanie do Twojej szafy i stylu.";
        }

        boolean primaryIsSmaller = recommendedSize.getRank() < alternativeSize.getRank();
        String areaNote = tightAreaHint.isBlank() ? "" : " (szczególnie " + tightAreaHint + ")";

        if (primaryIsSmaller) {
            String stretchNote = target.stretch() == FabricStretch.NONE
                    ? " — przy braku elastanu będzie bardziej obcisłe w ruchu"
                    : " — będzie wyraźniej dopasowane do sylwetki";
            return label + ": bardziej dopasowane" + areaNote + stretchNote + ".";
        } else {
            return label + ": swobodniejsze i bezpieczniejsze pod kątem komfortu" + areaNote
                    + ", bez ryzyka opięcia.";
        }
    }

    private String buildAlternativeFitDescription(
            StandardSize recommendedSize,
            StandardSize alternativeSize,
            TargetProduct target,
            String tightAreaHint
    ) {
        if (alternativeSize == null) {
            return null;
        }

        String altLabel = alternativeSize.displayLabel();
        boolean altIsLarger = alternativeSize.getRank() > recommendedSize.getRank();
        String areaNote = tightAreaHint.isBlank() ? "" : " (" + tightAreaHint + ")";

        if (altIsLarger) {
            return altLabel + ": będzie luźniejsze i wygodniejsze na co dzień" + areaNote
                    + " — wybierz je, jeśli cenisz większy zapas i swobodę.";
        } else {
            String cutNote = target.cut() == GarmentCut.OVERSIZE
                    ? " — przy kroju oversize nadal zachowa luz, ale mniej objętości"
                    : " — będzie bardziej obcisłe i blisko ciała";
            return altLabel + cutNote + " — wybierz je, jeśli wolisz mocniej dopasowany efekt.";
        }
    }

    private List<String> buildRiskNotes(
            List<ReferenceGarment> wardrobe,
            List<ReferenceGarment> historySignals,
            TargetProduct target,
            String tightAreaHint
    ) {
        List<String> notes = new ArrayList<>();

        if (target.stretch() == FabricStretch.NONE && target.cut() == GarmentCut.SLIM) {
            String area = tightAreaHint.isBlank() ? "w newralgicznych miejscach" : tightAreaHint;
            notes.add("Brak elastanu i dopasowany krój (SLIM) — " + area + " materiał nie ustąpi w ruchu.");
        } else if (target.stretch() == FabricStretch.NONE) {
            notes.add("Sztywny materiał bez elastanu — mniejsza tolerancja na różnice w wymiarach.");
        }

        if (!brandRegistry.isKnownBrand(target.brand())) {
            notes.add("Nieznana marka (" + target.brand() + ") — brak kalibracji rozmiarówki dla tego sklepu.");
        }

        boolean hasSameCategory = wardrobe.stream().anyMatch(g -> g.category() == target.category())
                || historySignals.stream().anyMatch(g -> g.category() == target.category());
        if (!hasSameCategory) {
            notes.add("Brak ubrań z tej samej kategorii (" + target.category() + ") w Twojej szafie referencyjnej.");
        }

        if (wardrobe.size() + historySignals.size() < 3) {
            notes.add("Mała liczba ubrań w profilu — dodaj jeszcze 1–2 sztuki, aby zmniejszyć margines błędu.");
        }

        if (!historySignals.isEmpty()) {
            notes.add("Uwzględniono historię wcześniejszych dopasowań (" + historySignals.size() + " potwierdzonych).");
        }

        return notes;
    }
}
