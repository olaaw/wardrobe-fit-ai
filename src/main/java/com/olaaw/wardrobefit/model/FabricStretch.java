package com.olaaw.wardrobefit.model;

/**
 * Fabric elasticity level affecting fit tolerance and prediction uncertainty.
 */
public enum FabricStretch {
    NONE(0.25, 15),
    LOW(0.0, 5),
    HIGH(-0.15, 0);

    private final double stretchOffset;
    private final int uncertaintyPenalty;

    FabricStretch(double stretchOffset, int uncertaintyPenalty) {
        this.stretchOffset = stretchOffset;
        this.uncertaintyPenalty = uncertaintyPenalty;
    }

    public double getStretchOffset() {
        return stretchOffset;
    }

    public int getUncertaintyPenalty() {
        return uncertaintyPenalty;
    }
}
