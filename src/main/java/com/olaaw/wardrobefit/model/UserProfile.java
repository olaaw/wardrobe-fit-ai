package com.olaaw.wardrobefit.model;

/**
 * User's height and optional body type (no tape measure needed).
 */
public record UserProfile(
        Integer heightCm,
        BodyType bodyType
) {
    public UserProfile {
        if (heightCm != null && (heightCm < 130 || heightCm > 220)) {
            throw new IllegalArgumentException("Height must be between 130 and 220 cm");
        }
        bodyType = bodyType != null ? bodyType : BodyType.UNKNOWN;
    }

    public static UserProfile defaultProfile() {
        return new UserProfile(null, BodyType.UNKNOWN);
    }
}
