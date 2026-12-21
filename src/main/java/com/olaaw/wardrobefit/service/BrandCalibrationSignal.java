package com.olaaw.wardrobefit.service;

/**
 * Anonymized fit outcome signal used for global brand sizing calibration.
 * Contains no user identifiers or body measurements.
 */
public record BrandCalibrationSignal(
        String brand,
        String outcome,
        boolean returned
) {
}
