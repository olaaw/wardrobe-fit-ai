package com.olaaw.wardrobefit.model;

/**
 * Optional seasonal color analysis type for stylist color advice.
 */
public enum ColorSeason {
    UNKNOWN("Nie znam"),
    SPRING("Wiosna"),
    SUMMER("Lato"),
    AUTUMN("Jesień"),
    WINTER("Zima");

    private final String polishLabel;

    ColorSeason(String polishLabel) {
        this.polishLabel = polishLabel;
    }

    public String getPolishLabel() {
        return polishLabel;
    }

    public ColorUndertone defaultUndertone() {
        return switch (this) {
            case SPRING, AUTUMN -> ColorUndertone.WARM;
            case SUMMER, WINTER -> ColorUndertone.COOL;
            case UNKNOWN -> ColorUndertone.UNKNOWN;
        };
    }
}
