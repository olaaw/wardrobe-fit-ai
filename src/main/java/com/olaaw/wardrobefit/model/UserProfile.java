package com.olaaw.wardrobefit.model;

/**
 * User's height, optional body type, optional EU bra size, optional body measurements (cm),
 * optional color profile (undertone & season), and sizing gender mode.
 */
public record UserProfile(
        Integer heightCm,
        BodyType bodyType,
        BraSize braSize,
        GenderMode genderMode,
        Integer bustCm,
        Integer waistCm,
        Integer hipsCm,
        ColorUndertone colorUndertone,
        ColorSeason colorSeason
) {
    public UserProfile {
        if (heightCm != null && (heightCm < 130 || heightCm > 220)) {
            throw new IllegalArgumentException("Height must be between 130 and 220 cm");
        }
        validateMeasurement("Bust/chest", bustCm, 60, 170);
        validateMeasurement("Waist", waistCm, 45, 160);
        validateMeasurement("Hips", hipsCm, 65, 180);

        bodyType = bodyType != null ? bodyType : BodyType.UNKNOWN;
        genderMode = genderMode != null ? genderMode : GenderMode.WOMEN;
        colorUndertone = colorUndertone != null ? colorUndertone : ColorUndertone.UNKNOWN;
        colorSeason = colorSeason != null ? colorSeason : ColorSeason.UNKNOWN;
        if (colorUndertone == ColorUndertone.UNKNOWN && colorSeason != ColorSeason.UNKNOWN) {
            colorUndertone = colorSeason.defaultUndertone();
        }
        if (genderMode == GenderMode.MEN) {
            braSize = null;
        }
    }

    public UserProfile(Integer heightCm, BodyType bodyType) {
        this(heightCm, bodyType, null, GenderMode.WOMEN, null, null, null, ColorUndertone.UNKNOWN, ColorSeason.UNKNOWN);
    }

    public UserProfile(Integer heightCm, BodyType bodyType, BraSize braSize) {
        this(heightCm, bodyType, braSize, GenderMode.WOMEN, null, null, null, ColorUndertone.UNKNOWN, ColorSeason.UNKNOWN);
    }

    public UserProfile(Integer heightCm, BodyType bodyType, BraSize braSize, GenderMode genderMode) {
        this(heightCm, bodyType, braSize, genderMode, null, null, null, ColorUndertone.UNKNOWN, ColorSeason.UNKNOWN);
    }

    public static UserProfile defaultProfile() {
        return new UserProfile(null, BodyType.UNKNOWN, null, GenderMode.WOMEN);
    }

    public boolean hasAnyMeasurements() {
        return bustCm != null || waistCm != null || hipsCm != null;
    }

    /**
     * Infers body silhouette when bust, waist, and hips measurements are all provided.
     */
    public BodyType inferBodyTypeFromMeasurements() {
        if (bustCm == null || waistCm == null || hipsCm == null) {
            return BodyType.UNKNOWN;
        }
        double waistToHip = waistCm / (double) hipsCm;
        if (hipsCm - bustCm >= 6 && waistCm <= hipsCm - 15) {
            return BodyType.PEAR;
        }
        if (bustCm - hipsCm >= 6) {
            return BodyType.INVERTED_TRIANGLE;
        }
        if (Math.abs(bustCm - hipsCm) <= 6 && waistCm <= Math.min(bustCm, hipsCm) - 18) {
            return BodyType.HOURGLASS;
        }
        if (waistToHip >= 0.85) {
            return BodyType.APPLE;
        }
        return BodyType.RECTANGLE;
    }

    private static void validateMeasurement(String label, Integer value, int min, int max) {
        if (value != null && (value < min || value > max)) {
            throw new IllegalArgumentException(label + " must be between " + min + " and " + max + " cm");
        }
    }
}
