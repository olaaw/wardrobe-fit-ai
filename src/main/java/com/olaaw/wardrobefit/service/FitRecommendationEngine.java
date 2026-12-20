package com.olaaw.wardrobefit.service;

import com.olaaw.wardrobefit.model.BodyType;
import com.olaaw.wardrobefit.model.ConfidenceLevel;
import com.olaaw.wardrobefit.model.FabricStretch;
import com.olaaw.wardrobefit.model.FitArea;
import com.olaaw.wardrobefit.model.FitDecisionVerdict;
import com.olaaw.wardrobefit.model.FitFeedback;
import com.olaaw.wardrobefit.model.FitPreference;
import com.olaaw.wardrobefit.model.FitRecommendation;
import com.olaaw.wardrobefit.model.GarmentCategory;
import com.olaaw.wardrobefit.model.GarmentCut;
import com.olaaw.wardrobefit.model.GarmentSilhouette;
import com.olaaw.wardrobefit.model.ReferenceGarment;
import com.olaaw.wardrobefit.model.StandardSize;
import com.olaaw.wardrobefit.model.TargetProduct;
import com.olaaw.wardrobefit.model.UserProfile;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Core sizing engine that predicts clothing size from existing wardrobe items,
 * height, body type (or inferred proportions), and past fit outcomes without
 * requiring body measurements.
 */
public class FitRecommendationEngine {

    private static final int BASE_CONFIDENCE = 92;
    private static final int MIN_CONFIDENCE = 35;
    private static final int MAX_CONFIDENCE = 95;
    private static final double BORDERLINE_THRESHOLD = 0.25;

    private final BrandSizingRegistry brandRegistry;
    private final FitAdviceFormatter adviceFormatter;

    public FitRecommendationEngine(BrandSizingRegistry brandRegistry) {
        this.brandRegistry = Objects.requireNonNull(brandRegistry, "Brand registry cannot be null");
        this.adviceFormatter = new FitAdviceFormatter(this.brandRegistry);
    }

    public FitRecommendation recommend(
            List<ReferenceGarment> wardrobe,
            FitPreference preference,
            TargetProduct target
    ) {
        return recommend(wardrobe, List.of(), UserProfile.defaultProfile(), preference, target);
    }

    public FitRecommendation recommend(
            List<ReferenceGarment> wardrobe,
            List<ReferenceGarment> learnedHistory,
            FitPreference preference,
            TargetProduct target
    ) {
        return recommend(wardrobe, learnedHistory, UserProfile.defaultProfile(), preference, target);
    }

    public FitRecommendation recommend(
            List<ReferenceGarment> wardrobe,
            List<ReferenceGarment> learnedHistory,
            UserProfile userProfile,
            FitPreference preference,
            TargetProduct target
    ) {
        if (wardrobe == null || wardrobe.isEmpty()) {
            throw new IllegalArgumentException("At least one reference garment is required");
        }
        Objects.requireNonNull(preference, "Fit preference cannot be null");
        Objects.requireNonNull(target, "Target product cannot be null");

        List<ReferenceGarment> historySignals = learnedHistory == null ? List.of() : learnedHistory;
        UserProfile profile = userProfile != null ? userProfile : UserProfile.defaultProfile();
        BodyType effectiveBodyType = resolveEffectiveBodyType(profile, wardrobe);

        double baselineRank = calculateWeightedBaseline(wardrobe, historySignals, target, profile);
        double targetBrandOffset = brandRegistry.getBrandOffset(target.brand());
        double silhouetteOffset = calculateSilhouetteBodyOffset(effectiveBodyType, target);
        double braBustOffset = calculateBraBustOffset(profile, target);
        double waistHipOffset = calculateWaistHipMeasurementOffset(profile, effectiveBodyType, target);

        double adjustedRank = baselineRank
                + targetBrandOffset
                + target.cut().getCutOffset()
                + target.stretch().getStretchOffset()
                + silhouetteOffset
                + braBustOffset
                + waistHipOffset
                + preference.getPreferenceOffset();

        int roundedRank = (int) Math.round(adjustedRank);
        StandardSize recommendedSize = StandardSize.fromRank(roundedRank);
        StandardSize alternativeSize = resolveAlternativeSize(adjustedRank, recommendedSize);

        int confidencePercent = calculateConfidence(wardrobe, historySignals, target, adjustedRank, recommendedSize);
        ConfidenceLevel confidenceLevel = ConfidenceLevel.fromPercent(confidencePercent);
        String tightAreaHint = findTightAreaHint(wardrobe);

        String primaryFitDescription = adviceFormatter.buildPrimaryFitDescription(
                recommendedSize, alternativeSize, confidenceLevel, target, tightAreaHint, profile.genderMode()
        );
        String alternativeFitDescription = adviceFormatter.buildAlternativeFitDescription(
                recommendedSize, alternativeSize, target, tightAreaHint, profile.genderMode()
        );
        String styleMatchAdvice = adviceFormatter.buildStyleMatchAdvice(
                profile.bodyType(), effectiveBodyType, target, profile.genderMode()
        );
        String lengthAdvice = adviceFormatter.buildLengthAdvice(
                profile.heightCm(), wardrobe, target, profile.genderMode()
        );
        String colorAdvice = ColorStylistAdvisor.buildColorAdvice(target.color(), profile);
        List<String> riskNotes = adviceFormatter.buildRiskNotes(wardrobe, historySignals, target, tightAreaHint, profile);
        FitDecisionVerdict decisionVerdict = resolveDecisionVerdict(
                wardrobe, profile, effectiveBodyType, target, alternativeSize, confidencePercent, confidenceLevel
        );
        String verdictHeadline = buildVerdictHeadline(
                decisionVerdict, recommendedSize, alternativeSize, profile.genderMode()
        );

        return new FitRecommendation(
                recommendedSize,
                alternativeSize,
                confidencePercent,
                confidenceLevel,
                decisionVerdict,
                verdictHeadline,
                primaryFitDescription,
                alternativeFitDescription,
                styleMatchAdvice,
                lengthAdvice,
                colorAdvice,
                riskNotes
        );
    }

    /**
     * Suggests the safest, most flattering clothing cuts for the user
     * based on height and body type (or inferred wardrobe signals).
     */
    public List<String> suggestBestClothingChoices(List<ReferenceGarment> wardrobe, UserProfile userProfile) {
        UserProfile profile = userProfile != null ? userProfile : UserProfile.defaultProfile();
        List<ReferenceGarment> items = wardrobe == null ? List.of() : wardrobe;
        BodyType effectiveBodyType = resolveEffectiveBodyType(profile, items);
        return adviceFormatter.suggestBestClothingChoices(effectiveBodyType, profile);
    }

    private FitDecisionVerdict resolveDecisionVerdict(
            List<ReferenceGarment> wardrobe,
            UserProfile profile,
            BodyType effectiveBodyType,
            TargetProduct target,
            StandardSize alternativeSize,
            int confidencePercent,
            ConfidenceLevel confidenceLevel
    ) {
        boolean rigidFitted = target.stretch() == FabricStretch.NONE
                && (target.cut() == GarmentCut.SLIM || target.silhouette() == GarmentSilhouette.FITTED_PENCIL);

        boolean upperConflict = target.category().getBodyZone() != GarmentCategory.BodyZone.LOWER
                && ((profile.braSize() != null && profile.braSize().cup().isFullBust())
                || wardrobe.stream().anyMatch(g ->
                (g.fitArea() == FitArea.BUST || g.fitArea() == FitArea.SHOULDERS)
                        && (g.fitFeedback() == FitFeedback.TOO_TIGHT || g.fitFeedback() == FitFeedback.SLIGHTLY_TIGHT))
                || effectiveBodyType == BodyType.INVERTED_TRIANGLE);

        boolean lowerConflict = (target.category() == GarmentCategory.TROUSERS || target.category() == GarmentCategory.DRESS)
                && ((target.category() == GarmentCategory.TROUSERS && wardrobe.stream().anyMatch(g ->
                g.trouserFit() != null && g.trouserFit().isRoomyCut()))
                || wardrobe.stream().anyMatch(g -> g.fitArea() == FitArea.HIPS
                && (g.fitFeedback() == FitFeedback.TOO_TIGHT || g.fitFeedback() == FitFeedback.SLIGHTLY_TIGHT))
                || effectiveBodyType == BodyType.PEAR);

        if (confidencePercent < 50 || (rigidFitted && (confidencePercent < 62 || upperConflict || lowerConflict))) {
            return FitDecisionVerdict.SKIP_HIGH_RISK;
        }
        if (alternativeSize != null || confidenceLevel != ConfidenceLevel.HIGH || hasHighWardrobeVariance(wardrobe, target)) {
            return FitDecisionVerdict.TRY_TWO_SIZES;
        }
        return FitDecisionVerdict.BUY;
    }

    private String buildVerdictHeadline(
            FitDecisionVerdict verdict,
            StandardSize recommendedSize,
            StandardSize alternativeSize,
            com.olaaw.wardrobefit.model.GenderMode genderMode
    ) {
        String recLabel = recommendedSize.displayLabel(genderMode);
        return switch (verdict) {
            case BUY -> "Bezpieczny zakup — bierz " + recLabel;
            case TRY_TWO_SIZES -> alternativeSize != null
                    ? "Na granicy — zamów " + recLabel + " i " + alternativeSize.displayLabel(genderMode)
                    : "Warto przymierzyć — weź " + recLabel + " (umiarkowana pewność)";
            case SKIP_HIGH_RISK -> "Wysokie ryzyko zwrotu — lepiej odpuść ten model (ew. przymierz "
                    + recLabel + ")";
        };
    }

    private BodyType resolveEffectiveBodyType(UserProfile profile, List<ReferenceGarment> wardrobe) {
        BodyType declared = profile.bodyType();
        if (declared != null && declared != BodyType.UNKNOWN) {
            return declared;
        }
        BodyType fromMeasurements = profile.inferBodyTypeFromMeasurements();
        if (fromMeasurements != BodyType.UNKNOWN) {
            return fromMeasurements;
        }
        boolean tightHips = wardrobe.stream().anyMatch(g ->
                g.fitArea() == FitArea.HIPS
                        && (g.fitFeedback() == FitFeedback.TOO_TIGHT || g.fitFeedback() == FitFeedback.SLIGHTLY_TIGHT));
        if (tightHips) {
            return BodyType.PEAR;
        }
        boolean tightUpper = wardrobe.stream().anyMatch(g ->
                (g.fitArea() == FitArea.BUST || g.fitArea() == FitArea.SHOULDERS)
                        && (g.fitFeedback() == FitFeedback.TOO_TIGHT || g.fitFeedback() == FitFeedback.SLIGHTLY_TIGHT));
        if (tightUpper) {
            return BodyType.INVERTED_TRIANGLE;
        }
        boolean tightWaist = wardrobe.stream().anyMatch(g ->
                g.fitArea() == FitArea.WAIST
                        && (g.fitFeedback() == FitFeedback.TOO_TIGHT || g.fitFeedback() == FitFeedback.SLIGHTLY_TIGHT));
        if (tightWaist) {
            return BodyType.APPLE;
        }
        return BodyType.UNKNOWN;
    }

    private double calculateSilhouetteBodyOffset(BodyType bodyType, TargetProduct target) {
        GarmentSilhouette silhouette = target.silhouette();
        boolean lowerBodyGarment = target.category() == GarmentCategory.DRESS
                || target.category() == GarmentCategory.SKIRT
                || target.category() == GarmentCategory.TROUSERS;

        if (bodyType == BodyType.PEAR && lowerBodyGarment) {
            if (silhouette == GarmentSilhouette.FLARED_A_LINE || silhouette == GarmentSilhouette.WRAP) {
                return -0.25;
            }
            if (silhouette == GarmentSilhouette.FITTED_PENCIL && target.stretch() == FabricStretch.NONE) {
                return 0.25;
            }
        }

        if (bodyType == BodyType.INVERTED_TRIANGLE
                && (target.category() == GarmentCategory.TOP
                || target.category() == GarmentCategory.BLOUSE
                || target.category() == GarmentCategory.SHIRT
                || target.category() == GarmentCategory.BLAZER)) {
            if (silhouette == GarmentSilhouette.FITTED_PENCIL && target.stretch() == FabricStretch.NONE) {
                return 0.25;
            }
        }

        if (bodyType == BodyType.APPLE && silhouette == GarmentSilhouette.WRAP) {
            return -0.15;
        }

        return 0.0;
    }

    private double calculateBraBustOffset(UserProfile profile, TargetProduct target) {
        if (profile.braSize() == null || target.category().getBodyZone() == GarmentCategory.BodyZone.LOWER) {
            return 0.0;
        }
        var cup = profile.braSize().cup();
        boolean fittedOrRigid = target.cut() == GarmentCut.SLIM
                || target.silhouette() == GarmentSilhouette.FITTED_PENCIL;

        if (cup.isVeryFullBust()) {
            if (target.stretch() == FabricStretch.NONE && fittedOrRigid) {
                return 0.5;
            }
            if (target.stretch() != FabricStretch.HIGH && target.cut() != GarmentCut.OVERSIZE) {
                return 0.25;
            }
        } else if (cup.isFullBust() && target.stretch() == FabricStretch.NONE && fittedOrRigid) {
            return 0.25;
        }
        return 0.0;
    }

    private double calculateWaistHipMeasurementOffset(
            UserProfile profile,
            BodyType effectiveBodyType,
            TargetProduct target
    ) {
        if (profile == null || profile.waistCm() == null || profile.hipsCm() == null) {
            return 0.0;
        }
        boolean lowerOrFittedDress = target.category() == GarmentCategory.TROUSERS
                || target.category() == GarmentCategory.SKIRT
                || (target.category() == GarmentCategory.DRESS && target.silhouette() == GarmentSilhouette.FITTED_PENCIL);
        if (!lowerOrFittedDress || target.stretch() != FabricStretch.NONE) {
            return 0.0;
        }
        boolean fittedLower = target.cut() == GarmentCut.SLIM || target.silhouette() == GarmentSilhouette.FITTED_PENCIL;
        if (!fittedLower) {
            return 0.0;
        }
        int hipWaistDiff = profile.hipsCm() - profile.waistCm();
        boolean alreadyAdjustedByPearPencil = effectiveBodyType == BodyType.PEAR
                && target.silhouette() == GarmentSilhouette.FITTED_PENCIL;
        if (hipWaistDiff >= 28 && !alreadyAdjustedByPearPencil) {
            return 0.15;
        }
        return 0.0;
    }

    private double calculateWeightedBaseline(
            List<ReferenceGarment> wardrobe,
            List<ReferenceGarment> historySignals,
            TargetProduct target,
            UserProfile profile
    ) {
        GarmentCategory.BodyZone targetZone = target.category().getBodyZone();
        List<ReferenceGarment> allSignals = new ArrayList<>(wardrobe.size() + historySignals.size());
        allSignals.addAll(wardrobe);
        allSignals.addAll(historySignals);

        boolean hasMatchingZoneOrDress = switch (targetZone) {
            case UPPER -> allSignals.stream().anyMatch(g ->
                    g.category().getBodyZone() == GarmentCategory.BodyZone.UPPER
                            || g.category().getBodyZone() == GarmentCategory.BodyZone.FULL_BODY);
            case LOWER -> allSignals.stream().anyMatch(g ->
                    g.category().getBodyZone() == GarmentCategory.BodyZone.LOWER
                            || g.category().getBodyZone() == GarmentCategory.BodyZone.FULL_BODY);
            case FULL_BODY -> true;
        };

        if (targetZone == GarmentCategory.BodyZone.UPPER && !hasMatchingZoneOrDress && profile.braSize() != null) {
            return profile.braSize().estimatedUpperRank();
        }

        double weightedSum = 0.0;
        double totalWeight = 0.0;

        for (ReferenceGarment garment : wardrobe) {
            double zoneFactor = computeZoneFactor(garment.category().getBodyZone(), targetZone, hasMatchingZoneOrDress);
            if (zoneFactor == 0.0) {
                continue;
            }
            double weight = computeWeight(garment, target, 1.0) * zoneFactor;
            double trouserOffset = garment.trouserFit() != null
                    ? garment.trouserFit().getBaselineNormalizationOffset()
                    : 0.0;
            double stretchNorm = garment.stretch() == FabricStretch.HIGH
                    ? 0.15
                    : (garment.stretch() == FabricStretch.NONE ? -0.15 : 0.0);
            double silhouetteNorm = (garment.category() != GarmentCategory.TROUSERS && garment.silhouette() != null)
                    ? switch (garment.silhouette()) {
                        case OVERSIZE -> 0.2;
                        case FLARED_A_LINE, WRAP -> 0.1;
                        case FITTED_PENCIL -> -0.1;
                        case STRAIGHT -> 0.0;
                    }
                    : 0.0;
            double normalizedRank = garment.effectiveSizeRank()
                    - brandRegistry.getBrandOffset(garment.brand())
                    + trouserOffset
                    + stretchNorm
                    + silhouetteNorm;
            weightedSum += normalizedRank * weight;
            totalWeight += weight;
        }

        for (ReferenceGarment historical : historySignals) {
            double zoneFactor = computeZoneFactor(historical.category().getBodyZone(), targetZone, hasMatchingZoneOrDress);
            if (zoneFactor == 0.0) {
                continue;
            }
            double weight = computeWeight(historical, target, 1.3) * zoneFactor;
            double normalizedRank = historical.effectiveSizeRank() - brandRegistry.getBrandOffset(historical.brand());
            weightedSum += normalizedRank * weight;
            totalWeight += weight;
        }

        if (targetZone == GarmentCategory.BodyZone.FULL_BODY && target.silhouette() == GarmentSilhouette.FITTED_PENCIL) {
            double upperAvg = averageZoneRank(allSignals, GarmentCategory.BodyZone.UPPER);
            double lowerAvg = averageZoneRank(allSignals, GarmentCategory.BodyZone.LOWER);
            double maxZone = Math.max(upperAvg, lowerAvg);
            if (maxZone > 0.0 && totalWeight > 0.0) {
                double currentAvg = weightedSum / totalWeight;
                return Math.max(currentAvg, maxZone);
            }
        }

        return totalWeight > 0.0 ? weightedSum / totalWeight : 3.0;
    }

    private double computeZoneFactor(
            GarmentCategory.BodyZone garmentZone,
            GarmentCategory.BodyZone targetZone,
            boolean hasMatchingZoneOrDress
    ) {
        if (!hasMatchingZoneOrDress) {
            return 1.0;
        }
        if (targetZone == GarmentCategory.BodyZone.FULL_BODY) {
            return garmentZone == GarmentCategory.BodyZone.FULL_BODY ? 1.5 : 1.0;
        }
        if (garmentZone == targetZone) {
            return 1.5;
        }
        if (garmentZone == GarmentCategory.BodyZone.FULL_BODY) {
            return 0.6;
        }
        // Opposite zone (e.g. UPPER when predicting LOWER) does not distort the target zone.
        return 0.0;
    }

    private double averageZoneRank(List<ReferenceGarment> items, GarmentCategory.BodyZone zone) {
        return items.stream()
                .filter(g -> g.category().getBodyZone() == zone)
                .mapToDouble(g -> g.effectiveSizeRank() - brandRegistry.getBrandOffset(g.brand()))
                .average()
                .orElse(0.0);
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

        if (hasHighWardrobeVariance(wardrobe, target)) {
            confidence -= 10;
        }

        if (!historySignals.isEmpty()) {
            confidence += Math.min(6, historySignals.size() * 2);
        }

        return Math.clamp(confidence, MIN_CONFIDENCE, MAX_CONFIDENCE);
    }

    private boolean hasHighWardrobeVariance(List<ReferenceGarment> wardrobe, TargetProduct target) {
        if (wardrobe.size() < 2) {
            return false;
        }
        GarmentCategory.BodyZone targetZone = target.category().getBodyZone();
        if (targetZone == GarmentCategory.BodyZone.UPPER) {
            List<ReferenceGarment> upper = wardrobe.stream()
                    .filter(g -> g.category().getBodyZone() == GarmentCategory.BodyZone.UPPER)
                    .toList();
            List<ReferenceGarment> pool = upper.size() >= 2 ? upper : wardrobe.stream()
                    .filter(g -> g.category().getBodyZone() != GarmentCategory.BodyZone.LOWER)
                    .toList();
            return computeNormalizedSpread(pool) >= 1.5;
        }
        if (targetZone == GarmentCategory.BodyZone.LOWER) {
            List<ReferenceGarment> lower = wardrobe.stream()
                    .filter(g -> g.category().getBodyZone() == GarmentCategory.BodyZone.LOWER)
                    .toList();
            List<ReferenceGarment> pool = lower.size() >= 2 ? lower : wardrobe.stream()
                    .filter(g -> g.category().getBodyZone() != GarmentCategory.BodyZone.UPPER)
                    .toList();
            return computeNormalizedSpread(pool) >= 1.5;
        }
        if (target.silhouette() == GarmentSilhouette.FITTED_PENCIL) {
            return computeNormalizedSpread(wardrobe) >= 1.5;
        }
        List<ReferenceGarment> fullBody = wardrobe.stream()
                .filter(g -> g.category().getBodyZone() == GarmentCategory.BodyZone.FULL_BODY)
                .toList();
        if (fullBody.size() >= 2) {
            return computeNormalizedSpread(fullBody) >= 1.5;
        }
        List<ReferenceGarment> upper = wardrobe.stream()
                .filter(g -> g.category().getBodyZone() == GarmentCategory.BodyZone.UPPER)
                .toList();
        List<ReferenceGarment> lower = wardrobe.stream()
                .filter(g -> g.category().getBodyZone() == GarmentCategory.BodyZone.LOWER)
                .toList();
        return Math.max(computeNormalizedSpread(upper), computeNormalizedSpread(lower)) >= 1.5;
    }

    private double computeNormalizedSpread(List<ReferenceGarment> items) {
        if (items.size() < 2) {
            return 0.0;
        }
        double min = items.stream().mapToDouble(this::normalizedVarianceRank).min().orElse(0.0);
        double max = items.stream().mapToDouble(this::normalizedVarianceRank).max().orElse(0.0);
        return max - min;
    }

    private double normalizedVarianceRank(ReferenceGarment garment) {
        double trouserOffset = garment.trouserFit() != null
                ? garment.trouserFit().getBaselineNormalizationOffset()
                : 0.0;
        return garment.effectiveSizeRank() - brandRegistry.getBrandOffset(garment.brand()) + trouserOffset;
    }

    private String findTightAreaHint(List<ReferenceGarment> wardrobe) {
        return wardrobe.stream()
                .filter(g -> g.fitFeedback() == FitFeedback.TOO_TIGHT || g.fitFeedback() == FitFeedback.SLIGHTLY_TIGHT)
                .map(ReferenceGarment::fitArea)
                .filter(area -> area != null && area != FitArea.GENERAL && area != FitArea.LENGTH)
                .map(FitArea::getPolishLabel)
                .distinct()
                .collect(Collectors.joining(", "));
    }
}
