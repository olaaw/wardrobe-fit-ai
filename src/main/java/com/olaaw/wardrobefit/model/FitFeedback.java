package com.olaaw.wardrobefit.model;

/**
 * Describes how a reference garment from the user's wardrobe actually fits.
 */
public enum FitFeedback {
    TOO_TIGHT(1.0),
    SLIGHTLY_TIGHT(0.5),
    PERFECT(0.0),
    SLIGHTLY_LOOSE(-0.5),
    TOO_LOOSE(-1.0);

    private final double sizeOffset;

    FitFeedback(double sizeOffset) {
        this.sizeOffset = sizeOffset;
    }

    public double getSizeOffset() {
        return sizeOffset;
    }
}
