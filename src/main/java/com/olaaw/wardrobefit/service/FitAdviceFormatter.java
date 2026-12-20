package com.olaaw.wardrobefit.service;

import com.olaaw.wardrobefit.model.BodyType;
import com.olaaw.wardrobefit.model.ConfidenceLevel;
import com.olaaw.wardrobefit.model.FabricStretch;
import com.olaaw.wardrobefit.model.FitArea;
import com.olaaw.wardrobefit.model.FitFeedback;
import com.olaaw.wardrobefit.model.GarmentCategory;
import com.olaaw.wardrobefit.model.GarmentCut;
import com.olaaw.wardrobefit.model.GarmentLength;
import com.olaaw.wardrobefit.model.GarmentSilhouette;
import com.olaaw.wardrobefit.model.GenderMode;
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
        if (profile.genderMode() == GenderMode.MEN) {
            return suggestMenClothingChoices(effectiveBodyType, profile);
        }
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

    private List<String> suggestMenClothingChoices(BodyType effectiveBodyType, UserProfile profile) {
        List<String> suggestions = new ArrayList<>();
        switch (effectiveBodyType) {
            case INVERTED_TRIANGLE -> {
                suggestions.add("Koszule i T-shirty z dodatkiem elastanu (min. 2%) lub w kroju athletic/regular — dają swobodę w klatce i barkach.");
                suggestions.add("Marynarki o miękkiej konstrukcji ramion zamiast sztywnych, mocno watowanych fasonów.");
                suggestions.add("Spodnie chino lub jeansy regular/tapered dla zachowania dobrych proporcji.");
            }
            case APPLE -> {
                suggestions.add("Koszule o kroju regular lub lekko luźniejszym z przewiewnej bawełny/lnu — nie opinają pasa.");
                suggestions.add("Spodnie z średnim stanem i dodatkiem elastanu (2–3%) dla wygody w talii.");
                suggestions.add("Dzianinowe swetry i T-shirty o prostym kroju (straight) bez mocnego zwężenia.");
            }
            case PEAR -> {
                suggestions.add("Spodnie o kroju relaxed, straight lub athletic taper z elastanem — zapewniają komfort w udach i biodrach.");
                suggestions.add("Kurtki i marynarki z wyraźniejszą linią ramion, które równoważą proporcje.");
                suggestions.add("Koszule i swetry o klasycznej długości kończącej się w połowie bioder.");
            }
            case HOURGLASS, RECTANGLE -> {
                suggestions.add("Klasyczne kroje regular lub lekko dopasowane (tailored) w koszulach i marynarkach.");
                suggestions.add("Spodnie chino i jeansy straight lub slim-straight o równym dopasowaniu.");
                suggestions.add("Warstwowe zestawy (overshirt, lekka kurtka, T-shirt) świetnie budują proporcje.");
            }
            case UNKNOWN -> {
                suggestions.add("Najbezpieczniejszy wybór bez ryzyka zwrotu: koszule i T-shirty regular z 2–3% elastanu.");
                suggestions.add("Spodnie straight lub tapered z domieszką elastanu — najlepiej dopasowują się do różnych sylwetek.");
                suggestions.add("Dodaj do szafy choć jedno ubranie, które było za ciasne lub idealne (z zaznaczeniem miejsca), a doprecyzujemy fasony.");
            }
        }

        if (profile.heightCm() != null) {
            if (profile.heightCm() < 172) {
                suggestions.add("Przy wzroście " + profile.heightCm() + " cm zwracaj uwagę na długość rękawów i nogawek (szukaj krótszych nogawek L30).");
            } else if (profile.heightCm() > 186) {
                suggestions.add("Przy wzroście " + profile.heightCm() + " cm sprawdzaj długość rękawów oraz nogawek (szukaj linii Tall lub długości L34/L36).");
            }
        }
        return suggestions;
    }

    String buildPrimaryFitDescription(
            StandardSize recommendedSize,
            StandardSize alternativeSize,
            ConfidenceLevel confidenceLevel,
            TargetProduct target,
            String tightAreaHint,
            GenderMode genderMode
    ) {
        String label = recommendedSize.displayLabel(genderMode);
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
            String tightAreaHint,
            GenderMode genderMode
    ) {
        if (alternativeSize == null) {
            return null;
        }

        String altLabel = alternativeSize.displayLabel(genderMode);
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

    String buildStyleMatchAdvice(
            BodyType declaredBodyType,
            BodyType effectiveBodyType,
            TargetProduct target,
            GenderMode genderMode
    ) {
        GarmentSilhouette silhouette = target.silhouette();
        String prefix = declaredBodyType == BodyType.UNKNOWN && effectiveBodyType != BodyType.UNKNOWN
                ? "Na podstawie Twojej szafy (" + effectiveBodyType.getPolishLabel() + "): "
                : "";
        boolean isMen = genderMode == GenderMode.MEN;

        if (effectiveBodyType == BodyType.PEAR) {
            if (silhouette == GarmentSilhouette.FLARED_A_LINE || silhouette == GarmentSilhouette.WRAP) {
                return prefix + (isMen
                        ? "korzystny, swobodniejszy krój — daje komfort w udach i biodrach."
                        : "bardzo dobry fason — daje swobodę w biodrach i podkreśla talię.");
            }
            if (silhouette == GarmentSilhouette.FITTED_PENCIL && target.stretch() == FabricStretch.NONE) {
                return prefix + (isMen
                        ? "krój slim bez elastanu może być ciasny w udach i biodrach — bezpieczniejszy będzie fason regular lub z elastanem."
                        : "fason ołówkowy bez elastanu jest wymagający w biodrach — bezpieczniejszy będzie krój rozkloszowany lub kopertowy.");
            }
        }

        if (effectiveBodyType == BodyType.INVERTED_TRIANGLE) {
            if (silhouette == GarmentSilhouette.WRAP) {
                return prefix + (isMen
                        ? "wygodny krój zapewniający swobodę w klatce piersiowej i ramionach."
                        : "świetny fason kopertowy — dobrze układa się w biuście i równoważy ramiona.");
            }
            if (silhouette == GarmentSilhouette.FITTED_PENCIL && target.stretch() == FabricStretch.NONE) {
                return prefix + (isMen
                        ? "dopasowany fason bez elastanu może ciągnąć w klatce i ramionach — bezpieczniejszy będzie krój regular lub z elastanem."
                        : "dopasowany fason bez elastanu może być wymagający w biuście — bezpieczniejszy będzie krój kopertowy lub z dodatkiem elastanu.");
            }
        }

        if (effectiveBodyType == BodyType.APPLE
                && (silhouette == GarmentSilhouette.WRAP || silhouette == GarmentSilhouette.FLARED_A_LINE)) {
            return prefix + "korzystny fason — nie opina talii i ładnie układa się na sylwetce.";
        }

        if (!isMen && (silhouette == GarmentSilhouette.WRAP || silhouette == GarmentSilhouette.FLARED_A_LINE)) {
            return "Uniwersalny, bezpieczny fason — dobrze dopasowuje się do różnych sylwetek.";
        }

        return null;
    }

    String buildLengthAdvice(
            Integer userHeightCm,
            List<ReferenceGarment> wardrobe,
            TargetProduct target,
            GenderMode genderMode
    ) {
        String heightAdvice = buildHeightLengthAdvice(userHeightCm, target, genderMode);
        String wardrobeHint = buildWardrobeLengthHint(wardrobe, target, genderMode);
        if (heightAdvice != null && wardrobeHint != null) {
            return heightAdvice + " " + wardrobeHint;
        }
        return heightAdvice != null ? heightAdvice : wardrobeHint;
    }

    private String buildHeightLengthAdvice(Integer userHeightCm, TargetProduct target, GenderMode genderMode) {
        if (userHeightCm == null) {
            return null;
        }
        boolean isMen = genderMode == GenderMode.MEN;
        int defaultModelHeight = isMen ? 183 : 175;
        int referenceModelHeight = target.modelHeightCm() != null ? target.modelHeightCm() : defaultModelHeight;
        int diff = referenceModelHeight - userHeightCm;
        String modelLabel = target.modelHeightCm() != null
                ? (isMen ? "Model ze sklepu ma " : "Modelka ze sklepu ma ") + referenceModelHeight + " cm"
                : (isMen ? "Standardowy model w sklepie ma ok. " : "Standardowa modelka w sklepie ma ok. ") + referenceModelHeight + " cm";

        if (diff >= 10) {
            int approxExtraCm = Math.max(4, diff / 2);
            String parts = isMen ? "spodni/marynarki i rękawów" : "spódnicy/sukienki i rękawów";
            return modelLabel + ", a Ty " + userHeightCm + " cm — ubranie będzie na Tobie ok. "
                    + approxExtraCm + " cm dłuższe (zwróć uwagę na długość " + parts + ").";
        }
        if (diff <= -5) {
            return modelLabel + ", a Ty " + userHeightCm + " cm — przy Twoim wzroście długość może wypaść nieco krócej niż na zdjęciu.";
        }
        String modelWord = isMen ? "modela" : "modelki";
        return "Twój wzrost (" + userHeightCm + " cm) jest zbliżony do wzrostu " + modelWord + " — długość powinna wypaść podobnie jak na zdjęciu.";
    }

    private String buildWardrobeLengthHint(
            List<ReferenceGarment> wardrobe,
            TargetProduct target,
            GenderMode genderMode
    ) {
        if (wardrobe == null || wardrobe.isEmpty()) {
            return null;
        }
        List<ReferenceGarment> sameCategory = wardrobe.stream()
                .filter(g -> g.category() == target.category())
                .toList();
        List<ReferenceGarment> pool = !sameCategory.isEmpty()
                ? sameCategory
                : wardrobe.stream()
                .filter(g -> g.category().getBodyZone() == target.category().getBodyZone())
                .toList();
        if (pool.isEmpty()) {
            return null;
        }

        boolean hadTooShort = pool.stream().anyMatch(g ->
                g.fitArea() == FitArea.LENGTH
                        && (g.fitFeedback() == FitFeedback.TOO_TIGHT || g.fitFeedback() == FitFeedback.SLIGHTLY_TIGHT));
        if (hadTooShort) {
            return "W Twojej szafie podobne ubrania bywały przykrótkie — sprawdź długość rękawów/nogawek (lub szukaj linii Tall).";
        }

        boolean hadTooLong = pool.stream().anyMatch(g ->
                g.fitArea() == FitArea.LENGTH
                        && (g.fitFeedback() == FitFeedback.TOO_LOOSE || g.fitFeedback() == FitFeedback.SLIGHTLY_LOOSE));
        if (hadTooLong) {
            return "W Twojej szafie podobne ubrania bywały za długie — sprawdź długość całkowitą lub nogawki (np. Petite, 7/8 lub L30).";
        }

        long shortCount = pool.stream().filter(g -> g.length() == GarmentLength.SHORT).count();
        long regularCount = pool.stream().filter(g -> g.length() == GarmentLength.REGULAR).count();
        long longCount = pool.stream().filter(g -> g.length() == GarmentLength.LONG).count();

        boolean isMen = genderMode == GenderMode.MEN;
        if (shortCount > 0 && shortCount > longCount && shortCount >= regularCount) {
            return isMen
                    ? "W szafie wybierasz w tej strefie krótsze fasony — sprawdź długość nogawki (np. L30) lub korpusu."
                    : "W szafie wybierasz w tej kategorii głównie krótsze fasony (Krótka / Mini / 7/8) — przy pełnej długości sprawdź wymiary w tabeli.";
        }
        if (longCount > 0 && longCount > shortCount && longCount >= regularCount) {
            return isMen
                    ? "W szafie nosisz wydłużone fasony (Długa / Tall) — upewnij się, że rękawy lub nogawki (np. L34) nie będą za krótkie."
                    : "W szafie wybierasz w tej kategorii dłuższe fasony (Długa / Maxi / Tall) — sprawdź długość rękawów lub nogawki, aby nie wypadły za krótko.";
        }
        return null;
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

        if (target.category() == GarmentCategory.TROUSERS
                && (target.cut() == GarmentCut.SLIM || target.silhouette() == GarmentSilhouette.FITTED_PENCIL)
                && wardrobe.stream().anyMatch(g -> g.trouserFit() != null && g.trouserFit().isRoomyCut())) {
            notes.add("W szafie masz luźniejsze spodnie (wide-leg / mom fit) — przy fasonie slim/skinny zwróć uwagę na obwód ud i bioder.");
        }

        boolean wardrobeMostlyStretchyOrRoomy = !wardrobe.isEmpty() && wardrobe.stream()
                .allMatch(g -> g.stretch() == FabricStretch.HIGH
                        || g.silhouette() == GarmentSilhouette.FLARED_A_LINE
                        || g.silhouette() == GarmentSilhouette.OVERSIZE);
        if (wardrobeMostlyStretchyOrRoomy
                && target.stretch() == FabricStretch.NONE
                && (target.cut() == GarmentCut.SLIM || target.silhouette() == GarmentSilhouette.FITTED_PENCIL)) {
            notes.add("W szafie masz głównie elastyczne lub luźniejsze fasony — ten model nie ma elastanu i jest dopasowany.");
        }

        if (wardrobe.size() + historySignals.size() < 3) {
            notes.add("Mała liczba ubrań w profilu — dodaj jeszcze 1–2 sztuki, aby zmniejszyć margines błędu.");
        }

        if (profile != null && profile.waistCm() != null && profile.hipsCm() != null) {
            boolean lowerOrFittedDress = target.category() == GarmentCategory.TROUSERS
                    || target.category() == GarmentCategory.SKIRT
                    || (target.category() == GarmentCategory.DRESS && target.silhouette() == GarmentSilhouette.FITTED_PENCIL);
            if (lowerOrFittedDress) {
                int hipWaistDiff = profile.hipsCm() - profile.waistCm();
                boolean isMen = profile.genderMode() == GenderMode.MEN;
                if (!isMen && hipWaistDiff >= 28) {
                    notes.add("Duża różnica między talią a biodrami (" + hipWaistDiff
                            + " cm) — dobieraj rozmiar pod biodra, a w sztywnych spodniach/spódnicach szukaj kroju curvy, wyższego stanu z elastanem lub zakładki w pasie.");
                } else if (target.stretch() == FabricStretch.NONE
                        && ((!isMen && hipWaistDiff <= 14) || (isMen && hipWaistDiff <= 6))) {
                    notes.add("Niewielka różnica między talią a biodrami — przy sztywnym pasie bez elastanu sprawdź obwód talii (wygodniejszy będzie średni stan, elastyczny pas lub krój regular/straight).");
                }
            }
        }

        if (profile != null && profile.hasAnyMeasurements()) {
            StringBuilder dims = new StringBuilder();
            if (profile.bustCm() != null) dims.append(profile.genderMode() == GenderMode.MEN ? "klatka " : "biust ").append(profile.bustCm()).append(" cm");
            if (profile.waistCm() != null) {
                if (!dims.isEmpty()) dims.append(" / ");
                dims.append("talia ").append(profile.waistCm()).append(" cm");
            }
            if (profile.hipsCm() != null) {
                if (!dims.isEmpty()) dims.append(" / ");
                dims.append("biodra ").append(profile.hipsCm()).append(" cm");
            }
            if (!dims.isEmpty()) {
                boolean usedForBodyType = profile.bodyType() == BodyType.UNKNOWN
                        && profile.inferBodyTypeFromMeasurements() != BodyType.UNKNOWN;
                if (usedForBodyType) {
                    notes.add("Uwzględniono Twoje wymiary z profilu (" + dims + ") do wyznaczenia proporcji sylwetki.");
                } else {
                    notes.add("Zapisane wymiary z profilu (" + dims + ") — pomocnicze odniesienie (rozmiar wyliczany z Twojej szafy).");
                }
            }
        }

        if (!historySignals.isEmpty()) {
            notes.add("Uwzględniono historię wcześniejszych dopasowań (" + historySignals.size() + " potwierdzonych).");
        }

        return notes;
    }
}
