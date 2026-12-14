package com.olaaw.wardrobefit.ai;

import com.olaaw.wardrobefit.model.FabricStretch;
import com.olaaw.wardrobefit.model.GarmentCategory;
import com.olaaw.wardrobefit.model.GarmentCut;
import com.olaaw.wardrobefit.model.TargetProduct;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RuleBasedProductDescriptionParserTest {

    private final RuleBasedProductDescriptionParser parser = new RuleBasedProductDescriptionParser();

    @Test
    void parsesMohitoSlimDressWithLowElastane() {
        TargetProduct product = parser.parse(
                "Mohito sukienka ołówkowa dopasowana, 98% bawełna, 2% elastan"
        );

        assertEquals("Mohito", product.brand());
        assertEquals(GarmentCategory.DRESS, product.category());
        assertEquals(GarmentCut.SLIM, product.cut());
        assertEquals(FabricStretch.LOW, product.stretch());
    }

    @Test
    void parsesOversizeCottonShirtWithNoStretch() {
        TargetProduct product = parser.parse(
                "Zara koszula oversize, 100% bawełna, bez elastanu"
        );

        assertEquals("Zara", product.brand());
        assertEquals(GarmentCategory.TOP, product.category());
        assertEquals(GarmentCut.OVERSIZE, product.cut());
        assertEquals(FabricStretch.NONE, product.stretch());
    }
}
