package com.olaaw.wardrobefit.model;

import java.util.Objects;

/**
 * Optional EU bra size (band 60–105 in steps of 5, cup A–J) used as a
 * zero-tape-measure signal for upper-body and dress fit.
 */
public record BraSize(
        int bandEu,
        BraCup cup
) {
    public static final int MIN_BAND_EU = 60;
    public static final int MAX_BAND_EU = 105;

    public BraSize {
        if (bandEu < MIN_BAND_EU || bandEu > MAX_BAND_EU || bandEu % 5 != 0) {
            throw new IllegalArgumentException(
                    "EU bra band must be between 60 and 105 in steps of 5"
            );
        }
        Objects.requireNonNull(cup, "Bra cup cannot be null");
    }

    /**
     * Approximate upper-body StandardSize rank (1=XS .. 6=XXL) derived from EU band and cup,
     * used only as a fallback/blend when the wardrobe lacks upper-body items.
     */
    public double estimatedUpperRank() {
        double bandRank = switch (bandEu) {
            case 60, 65 -> 1.0; // XS
            case 70 -> 2.0;     // S
            case 75 -> 3.0;     // M
            case 80 -> 4.0;     // L
            case 85 -> 5.0;     // XL
            default -> 6.0;     // XXL (90-105)
        };
        double cupAdjustment = cup.isVeryFullBust() ? 0.5 : (cup.isFullBust() ? 0.25 : 0.0);
        return Math.min(6.0, bandRank + cupAdjustment);
    }

    public String formatted() {
        return bandEu + cup.name();
    }
}
