package com.olaaw.wardrobefit.model;

/**
 * Specific garment silhouette used to match cuts to body proportions.
 */
public enum GarmentSilhouette {
    FITTED_PENCIL("Ołówkowy / dopasowany"),
    FLARED_A_LINE("Rozkloszowany / trapezowy"),
    WRAP("Kopertowy / wiązany w talii"),
    STRAIGHT("Prosty"),
    OVERSIZE("Oversize / luźny");

    private final String polishLabel;

    GarmentSilhouette(String polishLabel) {
        this.polishLabel = polishLabel;
    }

    public String getPolishLabel() {
        return polishLabel;
    }
}
