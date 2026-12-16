package com.olaaw.wardrobefit.model;

/**
 * Optional garment length for wardrobe reference items (e.g. mini/midi/maxi or short/regular/tall).
 */
public enum GarmentLength {
    SHORT("Krótka / Mini / 7/8"),
    REGULAR("Standardowa / Midi"),
    LONG("Długa / Maxi / Tall");

    private final String polishLabel;

    GarmentLength(String polishLabel) {
        this.polishLabel = polishLabel;
    }

    public String getPolishLabel() {
        return polishLabel;
    }
}
