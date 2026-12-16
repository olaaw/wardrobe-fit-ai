package com.olaaw.wardrobefit.model;

/**
 * Optional trouser cut/style for reference trousers in the wardrobe,
 * normalizing roomy cuts (wide-leg, mom fit) vs narrow cuts (skinny, slim).
 */
public enum TrouserFit {
    SKINNY("Skinny / Rurki", -0.15),
    SLIM("Slim / Tapered", -0.1),
    STRAIGHT("Proste (Straight / Regular)", 0.0),
    MOM_CARROT("Mom fit / Carrot", 0.2),
    WIDE_LEG("Wide-leg / Relaxed", 0.25),
    CHINO_TAILORED("Chino / Garniturowe", 0.05);

    private final String polishLabel;
    private final double baselineNormalizationOffset;

    TrouserFit(String polishLabel, double baselineNormalizationOffset) {
        this.polishLabel = polishLabel;
        this.baselineNormalizationOffset = baselineNormalizationOffset;
    }

    public String getPolishLabel() {
        return polishLabel;
    }

    public double getBaselineNormalizationOffset() {
        return baselineNormalizationOffset;
    }

    public boolean isRoomyCut() {
        return this == MOM_CARROT || this == WIDE_LEG;
    }
}
