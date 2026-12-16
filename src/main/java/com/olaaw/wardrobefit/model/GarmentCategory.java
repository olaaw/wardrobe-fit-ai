package com.olaaw.wardrobefit.model;

/**
 * Supported garment categories grouped by body zone (upper, lower, full-body)
 * so top and bottom sizes can be predicted independently.
 */
public enum GarmentCategory {
    DRESS(BodyZone.FULL_BODY),
    TOP(BodyZone.UPPER),
    BLOUSE(BodyZone.UPPER),
    SHIRT(BodyZone.UPPER),
    BLAZER(BodyZone.UPPER),
    TROUSERS(BodyZone.LOWER),
    SKIRT(BodyZone.LOWER),
    COAT(BodyZone.UPPER);

    public enum BodyZone {
        UPPER,
        LOWER,
        FULL_BODY
    }

    private final BodyZone bodyZone;

    GarmentCategory(BodyZone bodyZone) {
        this.bodyZone = bodyZone;
    }

    public BodyZone getBodyZone() {
        return bodyZone;
    }
}
