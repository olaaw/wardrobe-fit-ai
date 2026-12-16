package com.olaaw.wardrobefit.model;

/**
 * User's height, optional body type, optional EU bra size, and sizing gender mode (no tape measure needed).
 */
public record UserProfile(
        Integer heightCm,
        BodyType bodyType,
        BraSize braSize,
        GenderMode genderMode
) {
    public UserProfile {
        if (heightCm != null && (heightCm < 130 || heightCm > 220)) {
            throw new IllegalArgumentException("Height must be between 130 and 220 cm");
        }
        bodyType = bodyType != null ? bodyType : BodyType.UNKNOWN;
        genderMode = genderMode != null ? genderMode : GenderMode.WOMEN;
        if (genderMode == GenderMode.MEN) {
            braSize = null;
        }
    }

    public UserProfile(Integer heightCm, BodyType bodyType) {
        this(heightCm, bodyType, null, GenderMode.WOMEN);
    }

    public UserProfile(Integer heightCm, BodyType bodyType, BraSize braSize) {
        this(heightCm, bodyType, braSize, GenderMode.WOMEN);
    }

    public static UserProfile defaultProfile() {
        return new UserProfile(null, BodyType.UNKNOWN, null, GenderMode.WOMEN);
    }
}
