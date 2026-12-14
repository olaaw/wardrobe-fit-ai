package com.olaaw.wardrobefit.model;

/**
 * Cut of the target product influencing how forgiving the fit is.
 */
public enum GarmentCut {
    SLIM(0.35),
    REGULAR(0.0),
    OVERSIZE(-0.4);

    private final double cutOffset;

    GarmentCut(double cutOffset) {
        this.cutOffset = cutOffset;
    }

    public double getCutOffset() {
        return cutOffset;
    }
}
