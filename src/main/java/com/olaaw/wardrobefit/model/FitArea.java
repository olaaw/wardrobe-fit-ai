package com.olaaw.wardrobefit.model;

/**
 * Body area where a reference garment feels tight or loose,
 * enabling targeted fit advice without taking body measurements.
 */
public enum FitArea {
    GENERAL("ogólnie"),
    BUST("w biuście / klatce"),
    SHOULDERS("w ramionach"),
    WAIST("w talii"),
    HIPS("w biodrach"),
    LENGTH("na długość");

    private final String polishLabel;

    FitArea(String polishLabel) {
        this.polishLabel = polishLabel;
    }

    public String getPolishLabel() {
        return polishLabel;
    }
}
