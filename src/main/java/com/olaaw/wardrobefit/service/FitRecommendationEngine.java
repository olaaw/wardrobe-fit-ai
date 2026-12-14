package com.olaaw.wardrobefit.service;

import com.olaaw.wardrobefit.model.BodyType;
import com.olaaw.wardrobefit.model.ConfidenceLevel;
import com.olaaw.wardrobefit.model.FabricStretch;
import com.olaaw.wardrobefit.model.FitArea;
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

    public FitRecommendationEngine(BrandSizingRegistry brandRegistry) {
        this.brandRegistry = Objects.requireNonNull(brandRegistry, "Brand registry cannot be null");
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
        BodyType effectiveBodyType = resolveEffectiveBodyType(profile.bodyType(), wardrobe);

        double baselineRank = calculateWeightedBaseline(wardrobe, historySignals, target);
        double targetBrandOffset = brandRegistry.getBrandOffset(target.brand());
        double silhouetteOffset = calculateSilhouetteBodyOffset(effectiveBodyType, target);

        double adjustedRank = baselineRank
                + targetBrandOffset
                + target.cut().getCutOffset()
                + target.stretch().getStretchOffset()
                + silhouetteOffset
                + preference.getPreferenceOffset();

        int roundedRank = (int) Math.round(adjustedRank);
        StandardSize recommendedSize = StandardSize.fromRank(roundedRank);
        StandardSize alternativeSize = resolveAlternativeSize(adjustedRank, recommendedSize);

        int confidencePercent = calculateConfidence(wardrobe, historySignals, target, adjustedRank, recommendedSize);
        ConfidenceLevel confidenceLevel = ConfidenceLevel.fromPercent(confidencePercent);
        String tightAreaHint = findTightAreaHint(wardrobe);

        String primaryFitDescription = buildPrimaryFitDescription(
                recommendedSize, alternativeSize, confidenceLevel, target, tightAreaHint
        );
        String alternativeFitDescription = buildAlternativeFitDescription(
                recommendedSize, alternativeSize, target, tightAreaHint
        );
        String styleMatchAdvice = buildStyleMatchAdvice(profile.bodyType(), effectiveBodyType, target);
        String lengthAdvice = buildLengthAdvice(profile.heightCm(), target);
        List<String> riskNotes = buildRiskNotes(wardrobe, historySignals, target, tightAreaHint);

        return new FitRecommendation(
                recommendedSize,
                alternativeSize,
                confidencePercent,
                confidenceLevel,
                primaryFitDescription,
                alternativeFitDescription,
                styleMatchAdvice,
                lengthAdvice,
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
        BodyType effectiveBodyType = resolveEffectiveBodyType(profile.bodyType(), items);

        List<String> suggestions = new ArrayList<>();

        switch (effectiveBodyType) {
            case PEAR -> {
                suggestions.add("Sukienki i spódnice rozkloszowane (litera A) lub kopertowe — dają komfort w biodrach i podkreślają talię.");
                suggestions.add("Spodnie z wyższym stanem i dodatkiem elastanu (min. 2%) lub fason wide-leg / mom fit.");
                suggestions.add("Góry z ciekawym dekoltem, bufkami lub marynarki z zaznaczonymi ramionami dla wyrównania proporcji.");
            }
            case INVERTED_TRIANGLE -> {
                suggestions.add("Dekolty w serek (V-neck) i kopertowe bluzki — optycznie wysmuklają górę i dają zapas w biuście.");
                suggestions.add("Sukienki i spódnice o kroju trapezowym lub plisowanym, które dodają lekkości w biodrach.");
                suggestions.add("Unikaj sztywnych marynarek bez elastanu przy dopasowanym kroju — szukaj miękkich tkanin lub wiązania w talii.");
            }
            case APPLE -> {
                suggestions.add("Sukienki kopertowe, odcinane pod biustem (empire) lub o kroju litery A — nie opinają talii.");
                suggestions.add("Bluzki o luźniejszym kroju (regular/oversize) z lejącej wiskozy lub dzianiny.");
                suggestions.add("Spodnie z elastycznym pasem lub średnim stanem i prostą nogawką.");
            }
            case HOURGLASS -> {
                suggestions.add("Fasony podkreślające talię: sukienki kopertowe, z paskiem lub dopasowane z dodatkiem elastanu.");
                suggestions.add("Spodnie z wysokim stanem i marynarki lekko taliowane.");
                suggestions.add("Unikaj bardzo sztywnych fasonów oversize bez zaznaczonej talii, jeśli chcesz podkreślić proporcje.");
            }
            case RECTANGLE -> {
                suggestions.add("Sukienki z wiązaniem w talii, falbaną lub rozkloszowanym dołem, które budują linię talii.");
                suggestions.add("Marynarki dwurzędowe i koszule wkładane w spodnie z wyższym stanem.");
                suggestions.add("Fasony pudełkowe i proste świetnie leżą na Twojej sylwetce bez poprawek.");
            }
            case UNKNOWN -> {
                suggestions.add("Najbezpieczniejszy wybór bez ryzyka zwrotu: sukienki kopertowe lub rozkloszowane z 2–5% elastanu.");
                suggestions.add("Bluzki o kroju regularnym lub lekko luźnym — łatwiej dopasowują się do różnych proporcji.");
                suggestions.add("Dodaj do szafy choć jedno ubranie, które było za ciasne lub idealne (z zaznaczeniem miejsca), a zawęzimy fasony jeszcze dokładniej.");
            }
        }

        if (profile.heightCm() != null) {
            if (profile.heightCm() < 162) {
                suggestions.add("Przy wzroście " + profile.heightCm() + " cm szukaj długości mini/midi (maxi często wymagają skrócenia) oraz spodni typu ankle / 7/8.");
            } else if (profile.heightCm() > 174) {
                suggestions.add("Przy wzroście " + profile.heightCm() + " cm zwracaj uwagę na długość rękawów i nogawek (szukaj linii Tall lub fasonów midi/maxi).");
            }
        }

        return suggestions;
    }

    private BodyType resolveEffectiveBodyType(BodyType declared, List<ReferenceGarment> wardrobe) {
        if (declared != null && declared != BodyType.UNKNOWN) {
            return declared;
        }
        boolean tightHips = wardrobe.stream().anyMatch(g ->
                g.fitArea() == FitArea.HIPS
                        && (g.fitFeedback() == FitFeedback.TOO_TIGHT || g.fitFeedback() == FitFeedback.SLIGHTLY_TIGHT));
        if (tightHips) {
            return BodyType.PEAR;
        }
        boolean tightBust = wardrobe.stream().anyMatch(g ->
                g.fitArea() == FitArea.BUST
                        && (g.fitFeedback() == FitFeedback.TOO_TIGHT || g.fitFeedback() == FitFeedback.SLIGHTLY_TIGHT));
        if (tightBust) {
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
                && (target.category() == GarmentCategory.TOP || target.category() == GarmentCategory.BLAZER)) {
            if (silhouette == GarmentSilhouette.FITTED_PENCIL && target.stretch() == FabricStretch.NONE) {
                return 0.25;
            }
        }

        if (bodyType == BodyType.APPLE && silhouette == GarmentSilhouette.WRAP) {
            return -0.15;
        }

        return 0.0;
    }

    private double calculateWeightedBaseline(
            List<ReferenceGarment> wardrobe,
            List<ReferenceGarment> historySignals,
            TargetProduct target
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

        double weightedSum = 0.0;
        double totalWeight = 0.0;

        for (ReferenceGarment garment : wardrobe) {
            double zoneFactor = computeZoneFactor(garment.category().getBodyZone(), targetZone, hasMatchingZoneOrDress);
            if (zoneFactor == 0.0) {
                continue;
            }
            double weight = computeWeight(garment, target, 1.0) * zoneFactor;
            double normalizedRank = garment.effectiveSizeRank() - brandRegistry.getBrandOffset(garment.brand());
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
            ConfidenceLevel confidenceLevel,
            TargetProduct target,
            String tightAreaHint
    ) {
        String label = recommendedSize.displayLabel();
        if (alternativeSize == null) {
            if (confidenceLevel == ConfidenceLevel.LOW) {
                return label + ": najbardziej prawdopodobny wybór przy obecnych danych (sprawdź uwagi poniżej).";
            }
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

    private String buildStyleMatchAdvice(BodyType declaredBodyType, BodyType effectiveBodyType, TargetProduct target) {
        GarmentSilhouette silhouette = target.silhouette();
        String prefix = declaredBodyType == BodyType.UNKNOWN && effectiveBodyType != BodyType.UNKNOWN
                ? "Na podstawie Twojej szafy (" + effectiveBodyType.getPolishLabel() + "): "
                : "";

        if (effectiveBodyType == BodyType.PEAR) {
            if (silhouette == GarmentSilhouette.FLARED_A_LINE || silhouette == GarmentSilhouette.WRAP) {
                return prefix + "bardzo dobry fason — daje swobodę w biodrach i podkreśla talię.";
            }
            if (silhouette == GarmentSilhouette.FITTED_PENCIL && target.stretch() == FabricStretch.NONE) {
                return prefix + "fason ołówkowy bez elastanu jest wymagający w biodrach — bezpieczniejszy będzie krój rozkloszowany lub kopertowy.";
            }
        }

        if (effectiveBodyType == BodyType.INVERTED_TRIANGLE) {
            if (silhouette == GarmentSilhouette.WRAP) {
                return prefix + "świetny fason kopertowy — dobrze układa się w biuście i równoważy ramiona.";
            }
            if (silhouette == GarmentSilhouette.FITTED_PENCIL && target.stretch() == FabricStretch.NONE) {
                return prefix + "dopasowany fason bez elastanu może być wymagający w biuście — bezpieczniejszy będzie krój kopertowy lub z dodatkiem elastanu.";
            }
        }

        if (effectiveBodyType == BodyType.APPLE
                && (silhouette == GarmentSilhouette.WRAP || silhouette == GarmentSilhouette.FLARED_A_LINE)) {
            return prefix + "korzystny fason — nie opina talii i ładnie układa się na sylwetce.";
        }

        if (silhouette == GarmentSilhouette.WRAP || silhouette == GarmentSilhouette.FLARED_A_LINE) {
            return "Uniwersalny, bezpieczny fason — dobrze dopasowuje się do różnych sylwetek.";
        }

        return null;
    }

    private String buildLengthAdvice(Integer userHeightCm, TargetProduct target) {
        if (userHeightCm == null) {
            return null;
        }
        int referenceModelHeight = target.modelHeightCm() != null ? target.modelHeightCm() : 175;
        int diff = referenceModelHeight - userHeightCm;
        String modelLabel = target.modelHeightCm() != null
                ? "Modelka ze sklepu ma " + referenceModelHeight + " cm"
                : "Standardowa modelka w sklepie ma ok. " + referenceModelHeight + " cm";

        if (diff >= 10) {
            int approxExtraCm = Math.max(4, diff / 2);
            return modelLabel + ", a Ty " + userHeightCm + " cm — ubranie będzie na Tobie ok. "
                    + approxExtraCm + " cm dłuższe (zwróć uwagę na długość spódnicy/sukienki i rękawów).";
        }
        if (diff <= -5) {
            return modelLabel + ", a Ty " + userHeightCm + " cm — przy Twoim wzroście długość może wypaść nieco krócej niż na zdjęciu.";
        }
        return "Twój wzrost (" + userHeightCm + " cm) jest zbliżony do wzrostu modelki — długość powinna wypaść podobnie jak na zdjęciu.";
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
            notes.add("Brak elastanu i dopasowany krój — " + area + " materiał nie ustąpi w ruchu.");
        } else if (target.stretch() == FabricStretch.NONE) {
            notes.add("Sztywny materiał bez elastanu — mniejsza tolerancja na różnice w wymiarach.");
        }

        if (!brandRegistry.isKnownBrand(target.brand())) {
            notes.add("Nieznana marka (" + target.brand() + ") — brak kalibracji rozmiarówki dla tego sklepu.");
        }

        boolean hasSameCategory = wardrobe.stream().anyMatch(g -> g.category() == target.category())
                || historySignals.stream().anyMatch(g -> g.category() == target.category());
        if (!hasSameCategory) {
            notes.add("Brak ubrań z tej samej kategorii w Twojej szafie referencyjnej.");
        }

        GarmentCategory.BodyZone targetZone = target.category().getBodyZone();
        if (targetZone == GarmentCategory.BodyZone.UPPER
                && wardrobe.stream().noneMatch(g -> g.category().getBodyZone() != GarmentCategory.BodyZone.LOWER)) {
            notes.add("W szafie masz na razie tylko dół (spodnie/spódnice) — wynik dla góry może być mniej dokładny.");
        } else if (targetZone == GarmentCategory.BodyZone.LOWER
                && wardrobe.stream().noneMatch(g -> g.category().getBodyZone() != GarmentCategory.BodyZone.UPPER)) {
            notes.add("W szafie masz na razie tylko górę (bluzki/marynarki) — wynik dla dołu może być mniej dokładny.");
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
