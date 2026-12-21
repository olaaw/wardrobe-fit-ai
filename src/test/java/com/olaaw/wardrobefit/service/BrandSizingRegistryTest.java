package com.olaaw.wardrobefit.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BrandSizingRegistryTest {

    @Test
    void ignoresBrandsBelowMinimumGlobalSignalThreshold() {
        BrandSizingRegistry registry = new BrandSizingRegistry();
        registry.applyGlobalCalibration(List.of(
                new BrandCalibrationSignal("NewBoutique", "ZA_CIASNE", true),
                new BrandCalibrationSignal("NewBoutique", "ZA_CIASNE", true)
        ));

        assertFalse(registry.isKnownBrand("NewBoutique"));
        assertEquals(0.0, registry.getBrandOffset("NewBoutique"));
        assertEquals(0.0, registry.getLearnedDelta("NewBoutique"));
    }

    @Test
    void learnsNewBrandAndAdjustsKnownBrandWithBayesianShrinkageAndClamping() {
        BrandSizingRegistry registry = new BrandSizingRegistry();
        registry.applyGlobalCalibration(List.of(
                // 3 unanimous ZA_CIASNE (non-returned, weight 1.0 each) -> 3 / (3 + 6) = 0.33
                new BrandCalibrationSignal("NewBoutique", "ZA_CIASNE", false),
                new BrandCalibrationSignal("newboutique", "ZA_CIASNE", false),
                new BrandCalibrationSignal("NewBoutique", "ZA_CIASNE", false),
                // 3 unanimous ZA_CIASNE returns on Zara (weight 1.5 each -> 4.5 / 10.5 = 0.43 -> clamped to 0.35)
                new BrandCalibrationSignal("Zara", "ZA_CIASNE", true),
                new BrandCalibrationSignal("Zara", "ZA_CIASNE", true),
                new BrandCalibrationSignal("Zara", "ZA_CIASNE", true)
        ));

        assertTrue(registry.isKnownBrand("NewBoutique"));
        assertEquals(0.33, registry.getLearnedDelta("NewBoutique"));
        assertEquals(0.33, registry.getBrandOffset("NewBoutique"));

        assertEquals(0.25, registry.getBaseBrandOffset("Zara"));
        assertEquals(0.35, registry.getLearnedDelta("Zara"));
        assertEquals(0.60, registry.getBrandOffset("Zara"));
    }

    @Test
    void balancesTightAndPerfectSignalsAndClampsNegativeDelta() {
        BrandSizingRegistry registry = new BrandSizingRegistry();
        registry.applyGlobalCalibration(List.of(
                new BrandCalibrationSignal("Mohito", "ZA_CIASNE", false),
                new BrandCalibrationSignal("Mohito", "PASUJE", false),
                new BrandCalibrationSignal("Mohito", "PASUJE", false),
                new BrandCalibrationSignal("Mohito", "PASUJE", false)
        ));

        // 1.0 / (4.0 + 6.0) = 0.10
        assertEquals(0.10, registry.getLearnedDelta("Mohito"));
        assertEquals(0.10, registry.getBrandOffset("Mohito"));
    }
}
