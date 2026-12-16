package com.olaaw.wardrobefit.model;

/**
 * EU bra cup sizes from A to J for optional upper-body fit refinement.
 */
public enum BraCup {
    A, B, C, D, E, F, G, H, I, J;

    public boolean isFullBust() {
        return ordinal() >= D.ordinal();
    }

    public boolean isVeryFullBust() {
        return ordinal() >= F.ordinal();
    }
}
