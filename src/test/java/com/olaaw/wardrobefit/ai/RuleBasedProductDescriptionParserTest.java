package com.olaaw.wardrobefit.ai;

import com.olaaw.wardrobefit.model.FabricStretch;
import com.olaaw.wardrobefit.model.GarmentCategory;
import com.olaaw.wardrobefit.model.GarmentCut;
import com.olaaw.wardrobefit.model.GarmentSilhouette;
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
        assertEquals(GarmentCategory.SHIRT, product.category());
        assertEquals(GarmentCut.OVERSIZE, product.cut());
        assertEquals(FabricStretch.NONE, product.stretch());
    }

    @Test
    void parsesTshirtAsTopCategory() {
        TargetProduct product = parser.parse("H&M t-shirt bawełniany, 5% elastan");

        assertEquals("H&M", product.brand());
        assertEquals(GarmentCategory.TOP, product.category());
    }

    @Test
    void detectsSilhouetteAndModelHeightFromDescription() {
        TargetProduct product = parser.parse(
                "Mohito sukienka rozkloszowana, modelka ma 176 cm i nosi S"
        );

        assertEquals(GarmentSilhouette.FLARED_A_LINE, product.silhouette());
        assertEquals(176, product.modelHeightCm());
    }

    @Test
    void detectsMenswearAndSportBrands() {
        TargetProduct levis = parser.parse("Levi's 501 jeansy regular 100% bawełna");
        assertEquals("Levi's", levis.brand());
        assertEquals(GarmentCategory.TROUSERS, levis.category());
        assertEquals(FabricStretch.NONE, levis.stretch());

        TargetProduct vistula = parser.parse("Vistula marynarka slim wełniana");
        assertEquals("Vistula", vistula.brand());
        assertEquals(GarmentCategory.BLAZER, vistula.category());
    }
}
