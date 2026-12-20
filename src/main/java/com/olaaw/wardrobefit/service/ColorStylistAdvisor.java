package com.olaaw.wardrobefit.service;

import com.olaaw.wardrobefit.model.ColorSeason;
import com.olaaw.wardrobefit.model.ColorUndertone;
import com.olaaw.wardrobefit.model.UserProfile;

import java.util.List;
import java.util.Locale;

/**
 * Pure-Java stylist advisor that evaluates a garment's color against the user's
 * optional color undertone and seasonal color palette.
 */
public final class ColorStylistAdvisor {

    private static final List<String> EXPLICIT_COOL_MODIFIERS = List.of("chłodn", "chlodn", "zimn");
    private static final List<String> EXPLICIT_WARM_MODIFIERS = List.of("ciepł", "ciepl");

    private static final List<String> WARM_KEYWORDS = List.of(
            "beż", "bez", "karmel", "camel", "brąz", "braz", "czekolad", "espresso", "koniak",
            "oliwk", "khaki", "musztard", "miod", "złot", "zlot", "terakot", "rdz", "koral",
            "łososi", "lososi", "brzoskwini", "morel", "ecru", "krem", "śmietank", "smietank",
            "pomarańcz", "pomarancz", "żółt", "zolt", "ciepła zieleń", "butelkow"
    );

    private static final List<String> COOL_KEYWORDS = List.of(
            "granat", "błękit", "blekit", "niebiesk", "kobalt", "chabr",
            "fiolet", "lawend", "śliwk", "sliwk", "burgund", "bord", "malin", "fuksj", "róż", "roz",
            "pudrow", "szar", "grafit", "stalow", "srebr", "śnieżn", "sniezn", "czysta biel",
            "mięt", "miet", "szmaragd", "turkus", "petrol", "jeans", "denim", "antracyt"
    );

    private static final List<String> UNIVERSAL_KEYWORDS = List.of(
            "czarn", "biał", "bial", "kości słoniowej", "ivory", "taupe", "piaskow", "wielokolor"
    );

    private ColorStylistAdvisor() {
    }

    /**
     * Returns +1 for a strong match, 0 for neutral/universal/unknown, -1 for a likely undertone clash.
     */
    public static int scoreColorMatch(String rawColor, UserProfile profile) {
        if (rawColor == null || rawColor.isBlank() || profile == null) {
            return 0;
        }
        ColorUndertone userUndertone = resolveUndertone(profile);
        if (userUndertone == ColorUndertone.UNKNOWN) {
            return 0;
        }
        ColorTone garmentTone = detectTone(rawColor);
        if (garmentTone == ColorTone.UNIVERSAL || garmentTone == ColorTone.UNKNOWN) {
            return 0;
        }
        if (userUndertone == ColorUndertone.NEUTRAL) {
            return 1;
        }
        if ((userUndertone == ColorUndertone.WARM && garmentTone == ColorTone.WARM)
                || (userUndertone == ColorUndertone.COOL && garmentTone == ColorTone.COOL)) {
            return 1;
        }
        return -1;
    }

    public static String buildColorAdvice(String rawColor, UserProfile profile) {
        if (rawColor == null || rawColor.isBlank()) {
            return null;
        }
        String color = rawColor.trim();
        ColorTone garmentTone = detectTone(color);
        ColorUndertone userUndertone = profile != null ? resolveUndertone(profile) : ColorUndertone.UNKNOWN;
        ColorSeason season = profile != null ? profile.colorSeason() : ColorSeason.UNKNOWN;
        String profileLabel = formatProfileColorLabel(userUndertone, season);

        if (userUndertone == ColorUndertone.UNKNOWN) {
            return switch (garmentTone) {
                case WARM -> "Kolor „" + color + "” ma ciepły odcień — świetnie ociepla stylizację (uzupełnij tonację w Profilu, aby ocenić dopasowanie do Twojej urody).";
                case COOL -> "Kolor „" + color + "” ma chłodny odcień — daje elegancki, czysty efekt (uzupełnij tonację w Profilu, aby ocenić dopasowanie do Twojej urody).";
                case UNIVERSAL -> "Kolor „" + color + "” jest bardzo uniwersalny i łatwo połączy się z większością bazy w szafie.";
                case UNKNOWN -> "Wybrany kolor: „" + color + "”. Uzupełnij swoją tonację w Profilu, aby otrzymywać spersonalizowane porady kolorystyczne.";
            };
        }

        if (garmentTone == ColorTone.UNIVERSAL) {
            return "Kolor „" + color + "” to bezpieczna, uniwersalna baza — dobrze zagra przy Twoim profilu (" + profileLabel + ").";
        }

        int score = scoreColorMatch(color, profile);
        if (score > 0) {
            if (userUndertone == ColorUndertone.NEUTRAL) {
                return "Kolor „" + color + "” ładnie współgra z Twoją neutralną tonacją — bezpieczny i twarzowy wybór.";
            }
            return "Kolor „" + color + "” świetnie pasuje do Twojego profilu kolorystycznego (" + profileLabel + ") — podkreśli urodę i będzie łatwy w stylizacji.";
        }
        if (score < 0) {
            String opposite = garmentTone == ColorTone.WARM ? "ciepły" : "chłodny";
            String tip = userUndertone == ColorUndertone.WARM
                    ? "cieplejszych odcieni (beż, karmel, oliwka, ecru, ciepły brąz)"
                    : "chłodniejszych odcieni (granat, chłodny beż/taupe, grafit, bordo, pudrowy róż)";
            return "Kolor „" + color + "” jest dość " + opposite + " przy Twoim profilu (" + profileLabel
                    + ") — blisko twarzy może lekko gasić cerę; jeśli masz wybór, rozważ wariant w " + tip + ".";
        }
        return "Kolor „" + color + "” ma neutralny charakter — łatwo dopasujesz go do reszty stylizacji.";
    }

    private static ColorUndertone resolveUndertone(UserProfile profile) {
        if (profile.colorUndertone() != null && profile.colorUndertone() != ColorUndertone.UNKNOWN) {
            return profile.colorUndertone();
        }
        return profile.colorSeason() != null ? profile.colorSeason().defaultUndertone() : ColorUndertone.UNKNOWN;
    }

    private static String formatProfileColorLabel(ColorUndertone undertone, ColorSeason season) {
        if (season != null && season != ColorSeason.UNKNOWN) {
            return undertone.getPolishLabel().toLowerCase(Locale.ROOT) + " · " + season.getPolishLabel();
        }
        return undertone.getPolishLabel().toLowerCase(Locale.ROOT) + " tonacja";
    }

    private static ColorTone detectTone(String rawColor) {
        String normalized = rawColor.toLowerCase(Locale.ROOT);
        for (String kw : EXPLICIT_COOL_MODIFIERS) {
            if (normalized.contains(kw)) {
                return ColorTone.COOL;
            }
        }
        for (String kw : EXPLICIT_WARM_MODIFIERS) {
            if (normalized.contains(kw)) {
                return ColorTone.WARM;
            }
        }
        for (String kw : WARM_KEYWORDS) {
            if (normalized.contains(kw)) {
                return ColorTone.WARM;
            }
        }
        for (String kw : COOL_KEYWORDS) {
            if (normalized.contains(kw)) {
                return ColorTone.COOL;
            }
        }
        for (String kw : UNIVERSAL_KEYWORDS) {
            if (normalized.contains(kw)) {
                return ColorTone.UNIVERSAL;
            }
        }
        return ColorTone.UNKNOWN;
    }

    private enum ColorTone {
        WARM, COOL, UNIVERSAL, UNKNOWN
    }
}
