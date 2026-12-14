package com.olaaw.wardrobefit.model;

/**
 * Qualitative confidence level derived from the numeric confidence percentage.
 */
public enum ConfidenceLevel {
    HIGH,
    MEDIUM,
    LOW;

    public static ConfidenceLevel fromPercent(int confidencePercent) {
        if (confidencePercent >= 80) {
            return HIGH;
        }
        if (confidencePercent >= 60) {
            return MEDIUM;
        }
        return LOW;
    }
}
