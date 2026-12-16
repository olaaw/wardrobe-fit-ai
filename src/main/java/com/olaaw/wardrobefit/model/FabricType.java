package com.olaaw.wardrobefit.model;

/**
 * Recognizable fabric types for wardrobe reference items, mapped to FabricStretch
 * so users can pick real materials (linen, denim, viscose, knit) instead of abstract stretch levels.
 */
public enum FabricType {
    COTTON_RIGID("Bawełna / koszulowa (sztywna)", FabricStretch.NONE),
    LINEN("Len (sztywny, bez elastanu)", FabricStretch.NONE),
    DENIM_RIGID("Jeans / denim sztywny (100% bawełna)", FabricStretch.NONE),
    DENIM_STRETCH("Jeans / denim ze stretchem", FabricStretch.LOW),
    VISCOSE_FLOWY("Wiskoza / satyna / lejąca", FabricStretch.NONE),
    WOOL_STRUCTURED("Wełna / garniturowa / płaszczowa", FabricStretch.NONE),
    POLYESTER_BLEND("Mieszanka z elastanem (lekki stretch)", FabricStretch.LOW),
    KNIT_ELASTIC("Dzianina / jersey / prążek (elastyczna)", FabricStretch.HIGH),
    LEATHER_FAUX("Skóra / eko-skóra", FabricStretch.NONE);

    private final String polishLabel;
    private final FabricStretch stretch;

    FabricType(String polishLabel, FabricStretch stretch) {
        this.polishLabel = polishLabel;
        this.stretch = stretch;
    }

    public String getPolishLabel() {
        return polishLabel;
    }

    public FabricStretch getStretch() {
        return stretch;
    }
}
