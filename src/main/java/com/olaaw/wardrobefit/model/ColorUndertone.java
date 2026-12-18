package com.olaaw.wardrobefit.model;

/**
 * User's preferred color undertone for stylist color advice.
 */
public enum ColorUndertone {
    UNKNOWN("Nie wiem"),
    WARM("Ciepła"),
    COOL("Chłodna"),
    NEUTRAL("Neutralna");

    private final String polishLabel;

    ColorUndertone(String polishLabel) {
        this.polishLabel = polishLabel;
    }

    public String getPolishLabel() {
        return polishLabel;
    }
}
