package com.olaaw.wardrobefit.model;

/**
 * User's general fit preference without needing body measurements.
 */
public enum FitPreference {
    FITTED(-0.2),
    REGULAR(0.0),
    RELAXED(0.3);

    private final double preferenceOffset;

    FitPreference(double preferenceOffset) {
        this.preferenceOffset = preferenceOffset;
    }

    public double getPreferenceOffset() {
        return preferenceOffset;
    }
}
