package com.olaaw.wardrobefit.service;

import com.olaaw.wardrobefit.model.BodyType;
import com.olaaw.wardrobefit.model.ConfidenceLevel;
import com.olaaw.wardrobefit.model.FabricStretch;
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

/**
 * Formats Polish fit descriptions, style match advice, length guidance, and risk notes
 * for recommendation responses and user profile suggestions.
 */
final class FitAdviceFormatter {

    private final BrandSizingRegistry brandRegistry;

    FitAdviceFormatter(BrandSizingRegistry brandRegistry) {
        this.brandRegistry = Objects.requireNonNull(brandRegistry, "Brand registry cannot be null");
    }

    List<String> suggestBestClothingChoices(BodyType effectiveBodyType, UserProfile profile) {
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

        if (profile.braSize() != null && profile.braSize().cup().isFullBust()) {
            suggestions.add("Przy miseczce " + profile.braSize().cup().name() + " (" + profile.braSize().formatted()
                    + ") świetnie sprawdzają się dekolty V-neck, fasony kopertowe oraz koszule i marynarki z min. 2% elastanu.");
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

    String buildPrimaryFitDescription(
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
        }
        return label + ": swobodniejsze i bezpieczniejsze pod kątem komfortu" + areaNote
                + ", bez ryzyka opięcia.";
    }

    String buildAlternativeFitDescription(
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
        }
        String cutNote = target.cut() == GarmentCut.OVERSIZE
                ? " — przy kroju oversize nadal zachowa luz, ale mniej objętości"
                : " — będzie bardziej obcisłe i blisko ciała";
        return altLabel + cutNote + " — wybierz je, jeśli wolisz mocniej dopasowany efekt.";
    }

    String buildStyleMatchAdvice(BodyType declaredBodyType, BodyType effectiveBodyType, TargetProduct target) {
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

    String buildLengthAdvice(Integer userHeightCm, TargetProduct target) {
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

    List<String> buildRiskNotes(
            List<ReferenceGarment> wardrobe,
            List<ReferenceGarment> historySignals,
            TargetProduct target,
            String tightAreaHint,
            UserProfile profile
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
            if (profile != null && profile.braSize() != null) {
                notes.add("W szafie masz tylko dół — wynik dla góry został wsparty Twoim rozmiarem biustonosza ("
                        + profile.braSize().formatted() + ").");
            } else {
                notes.add("W szafie masz na razie tylko dół (spodnie/spódnice) — wynik dla góry może być mniej dokładny.");
            }
        } else if (targetZone == GarmentCategory.BodyZone.LOWER
                && wardrobe.stream().noneMatch(g -> g.category().getBodyZone() != GarmentCategory.BodyZone.UPPER)) {
            notes.add("W szafie masz na razie tylko górę (bluzki/marynarki) — wynik dla dołu może być mniej dokładny.");
        }

        if (profile != null
                && profile.braSize() != null
                && profile.braSize().cup().isFullBust()
                && targetZone != GarmentCategory.BodyZone.LOWER
                && target.stretch() != FabricStretch.HIGH
                && (target.cut() == GarmentCut.SLIM
                || target.silhouette() == GarmentSilhouette.FITTED_PENCIL
                || target.stretch() == FabricStretch.NONE)) {
            String reason = target.stretch() == FabricStretch.NONE ? "braku elastanu" : "dopasowanym fasonie";
            notes.add("Przy miseczce " + profile.braSize().cup().name() + " i " + reason
                    + " zwróć uwagę na zapas w biuście (ryzyko opięcia lub rozchodzenia się zapięcia).");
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
