package com.olaaw.wardrobefit.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReferenceGarmentTest {

    @Test
    void rejectsBlankBrand() {
        assertThrows(IllegalArgumentException.class, () ->
                new ReferenceGarment("   ", GarmentCategory.DRESS, StandardSize.M, FitFeedback.PERFECT)
        );
    }

    @Test
    void trimsBrandAndCalculatesEffectiveRank() {
        ReferenceGarment garment = new ReferenceGarment(
                "  Mohito ",
                GarmentCategory.DRESS,
                StandardSize.M,
                FitFeedback.SLIGHTLY_TIGHT
        );

        assertEquals("Mohito", garment.brand());
        assertEquals(3.5, garment.effectiveSizeRank());
    }
}
