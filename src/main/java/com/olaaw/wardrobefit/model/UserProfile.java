package com.olaaw.wardrobefit.model;

/**
 * User's height, optional body type, and optional EU bra size (no tape measure needed).
 */
public record UserProfile(
        Integer heightCm,
        BodyType bodyType,
        BraSize braSize
) {
    public UserProfile {
        if (heightCm != null && (heightCm < 130 || heightCm > 220)) {
            throw new IllegalArgumentException("Height must be between 130 and 220 cm");
        }
        bodyType = bodyType != null ? bodyType : BodyType.UNKNOWN;
    }

    public UserProfile(Integer heightCm, BodyType bodyType) {
        this(heightCm, bodyType, null);
    }

    public static UserProfile defaultProfile() {
        return new UserProfile(null, BodyType.UNKNOWN, null);
    }
}
