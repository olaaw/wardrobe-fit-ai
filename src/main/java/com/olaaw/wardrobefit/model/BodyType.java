package com.olaaw.wardrobefit.model;

/**
 * User body shape options, including UNKNOWN when the user is unsure
 * (in which case the engine infers hints from wardrobe fit areas).
 */
public enum BodyType {
    UNKNOWN("Nie znam (dobierz z mojej szafy)"),
    HOURGLASS("Klepsydra (proporcjonalna)"),
    PEAR("Gruszka (szersze biodra)"),
    APPLE("Jabłko (pełniejsza talia)"),
    INVERTED_TRIANGLE("Szersze ramiona / pełniejszy biust"),
    RECTANGLE("Prosta / atletyczna");

    private final String polishLabel;

    BodyType(String polishLabel) {
        this.polishLabel = polishLabel;
    }

    public String getPolishLabel() {
        return polishLabel;
    }
}
