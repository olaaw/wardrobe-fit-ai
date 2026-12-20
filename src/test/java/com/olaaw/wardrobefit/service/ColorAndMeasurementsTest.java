package com.olaaw.wardrobefit.service;

import com.olaaw.wardrobefit.model.BodyType;
import com.olaaw.wardrobefit.model.ColorSeason;
import com.olaaw.wardrobefit.model.ColorUndertone;
import com.olaaw.wardrobefit.model.FabricStretch;
import com.olaaw.wardrobefit.model.FitArea;
import com.olaaw.wardrobefit.model.FitFeedback;
import com.olaaw.wardrobefit.model.FitPreference;
import com.olaaw.wardrobefit.model.FitRecommendation;
import com.olaaw.wardrobefit.model.GarmentCategory;
import com.olaaw.wardrobefit.model.GarmentCut;
import com.olaaw.wardrobefit.model.GarmentSilhouette;
import com.olaaw.wardrobefit.model.GenderMode;
import com.olaaw.wardrobefit.model.ReferenceGarment;
import com.olaaw.wardrobefit.model.StandardSize;
import com.olaaw.wardrobefit.model.TargetProduct;
import com.olaaw.wardrobefit.model.UserProfile;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ColorAndMeasurementsTest {

    private final FitRecommendationEngine engine = new FitRecommendationEngine(new BrandSizingRegistry());

    @Test
    void infersPearAndHourglassFromBodyMeasurements() {
        UserProfile pear = new UserProfile(165, BodyType.UNKNOWN, null, GenderMode.WOMEN, 86, 68, 100, ColorUndertone.UNKNOWN, ColorSeason.UNKNOWN);
        assertEquals(BodyType.PEAR, pear.inferBodyTypeFromMeasurements());

        UserProfile hourglass = new UserProfile(168, BodyType.UNKNOWN, null, GenderMode.WOMEN, 94, 68, 95, ColorUndertone.UNKNOWN, ColorSeason.UNKNOWN);
        assertEquals(BodyType.HOURGLASS, hourglass.inferBodyTypeFromMeasurements());
    }

    @Test
    void evaluatesColorMatchAgainstWarmAndCoolProfile() {
        UserProfile warmAutumn = new UserProfile(165, BodyType.UNKNOWN, null, GenderMode.WOMEN, null, null, null, ColorUndertone.WARM, ColorSeason.AUTUMN);
        assertEquals(1, ColorStylistAdvisor.scoreColorMatch("beżowy", warmAutumn));
        assertEquals(-1, ColorStylistAdvisor.scoreColorMatch("granatowy", warmAutumn));
        assertEquals(0, ColorStylistAdvisor.scoreColorMatch("czarny", warmAutumn));

        String positiveAdvice = ColorStylistAdvisor.buildColorAdvice("oliwkowy", warmAutumn);
        assertNotNull(positiveAdvice);
        assertTrue(positiveAdvice.contains("świetnie pasuje"));
    }

    @Test
    void recommendationIncludesColorAdviceAndMeasurementNote() {
        UserProfile profile = new UserProfile(
                164, BodyType.UNKNOWN, null, GenderMode.WOMEN,
                90, 68, 98, ColorUndertone.WARM, ColorSeason.AUTUMN
        );
        List<ReferenceGarment> wardrobe = List.of(
                new ReferenceGarment("Zara", GarmentCategory.BLAZER, StandardSize.M, FitFeedback.PERFECT, FitArea.GENERAL)
        );
        TargetProduct product = new TargetProduct(
                "Mango", "Marynarka wełniana", GarmentCategory.BLAZER,
                GarmentCut.REGULAR, FabricStretch.LOW, GarmentSilhouette.STRAIGHT, null, "karmelowy"
        );

        FitRecommendation rec = engine.recommend(wardrobe, List.of(), profile, FitPreference.REGULAR, product);

        assertNotNull(rec.colorAdvice());
        assertTrue(rec.colorAdvice().contains("karmelowy"));
        assertTrue(rec.riskNotes().stream().anyMatch(n -> n.contains("90 cm") && n.contains("98 cm")));
    }

    @Test
    void respectsExplicitCoolAndWarmColorModifiersBeforeBaseKeywords() {
        UserProfile coolSummer = new UserProfile(
                165, BodyType.UNKNOWN, null, GenderMode.WOMEN,
                null, null, null, ColorUndertone.COOL, ColorSeason.SUMMER
        );
        UserProfile warmAutumn = new UserProfile(
                165, BodyType.UNKNOWN, null, GenderMode.WOMEN,
                null, null, null, ColorUndertone.WARM, ColorSeason.AUTUMN
        );

        assertEquals(1, ColorStylistAdvisor.scoreColorMatch("chłodny beż", coolSummer));
        assertEquals(-1, ColorStylistAdvisor.scoreColorMatch("chłodny beż", warmAutumn));
        assertEquals(1, ColorStylistAdvisor.scoreColorMatch("chłodny brąz", coolSummer));
        assertEquals(1, ColorStylistAdvisor.scoreColorMatch("ciepły róż", warmAutumn));
        assertEquals(-1, ColorStylistAdvisor.scoreColorMatch("ciepły szary", coolSummer));
    }

    @Test
    void formatsMenEuSizesInVerdictAndFitDescriptions() {
        UserProfile menProfile = new UserProfile(
                182, BodyType.RECTANGLE, null, GenderMode.MEN,
                null, null, null, ColorUndertone.UNKNOWN, ColorSeason.UNKNOWN
        );
        List<ReferenceGarment> wardrobe = List.of(
                new ReferenceGarment("Reserved", GarmentCategory.SHIRT, StandardSize.M, FitFeedback.PERFECT, FitArea.GENERAL),
                new ReferenceGarment("Vistula", GarmentCategory.BLAZER, StandardSize.M, FitFeedback.PERFECT, FitArea.GENERAL)
        );
        TargetProduct product = new TargetProduct(
                "Reserved", "Koszula bawełniana", GarmentCategory.SHIRT,
                GarmentCut.REGULAR, FabricStretch.LOW, GarmentSilhouette.STRAIGHT, null, null
        );

        FitRecommendation rec = engine.recommend(wardrobe, List.of(), menProfile, FitPreference.REGULAR, product);

        assertEquals(StandardSize.M, rec.recommendedSize());
        assertTrue(rec.verdictHeadline().contains("M (48)"));
        assertTrue(rec.primaryFitDescription().contains("M (48)"));
    }
}
