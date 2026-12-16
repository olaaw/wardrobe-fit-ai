package com.olaaw.wardrobefit.service;

import com.olaaw.wardrobefit.model.BodyType;
import com.olaaw.wardrobefit.model.BraCup;
import com.olaaw.wardrobefit.model.BraSize;
import com.olaaw.wardrobefit.model.ConfidenceLevel;
import com.olaaw.wardrobefit.model.FabricStretch;
import com.olaaw.wardrobefit.model.FitArea;
import com.olaaw.wardrobefit.model.FitDecisionVerdict;
import com.olaaw.wardrobefit.model.FitFeedback;
import com.olaaw.wardrobefit.model.FitPreference;
import com.olaaw.wardrobefit.model.FitRecommendation;
import com.olaaw.wardrobefit.model.GarmentCategory;
import com.olaaw.wardrobefit.model.GarmentCut;
import com.olaaw.wardrobefit.model.GarmentLength;
import com.olaaw.wardrobefit.model.GarmentSilhouette;
import com.olaaw.wardrobefit.model.GenderMode;
import com.olaaw.wardrobefit.model.ReferenceGarment;
import com.olaaw.wardrobefit.model.StandardSize;
import com.olaaw.wardrobefit.model.TargetProduct;
import com.olaaw.wardrobefit.model.TrouserFit;
import com.olaaw.wardrobefit.model.UserProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FitRecommendationEngineTest {

    private FitRecommendationEngine engine;

    @BeforeEach
    void setUp() {
        engine = new FitRecommendationEngine(new BrandSizingRegistry());
    }

    @Test
    void throwsWhenWardrobeIsEmpty() {
        TargetProduct target = new TargetProduct(
                "Mohito", "Sukienka", GarmentCategory.DRESS, GarmentCut.REGULAR, FabricStretch.LOW
        );

        assertThrows(IllegalArgumentException.class, () ->
                engine.recommend(List.of(), FitPreference.REGULAR, target)
        );
    }

    @Test
    void recommendsExactSizeWithHighConfidenceForConsistentWardrobe() {
        List<ReferenceGarment> wardrobe = List.of(
                new ReferenceGarment("Mohito", GarmentCategory.DRESS, StandardSize.M, FitFeedback.PERFECT),
                new ReferenceGarment("Reserved", GarmentCategory.DRESS, StandardSize.M, FitFeedback.PERFECT),
                new ReferenceGarment("Mohito", GarmentCategory.TOP, StandardSize.M, FitFeedback.PERFECT)
        );
        TargetProduct target = new TargetProduct(
                "Mohito", "Sukienka dzianinowa", GarmentCategory.DRESS, GarmentCut.REGULAR, FabricStretch.HIGH
        );

        FitRecommendation result = engine.recommend(wardrobe, FitPreference.REGULAR, target);

        assertEquals(StandardSize.M, result.recommendedSize());
        assertTrue(result.getAlternativeSize().isEmpty());
        assertEquals(ConfidenceLevel.HIGH, result.confidenceLevel());
    }

    @Test
    void sizesUpAndAddsRiskNoteForRigidSlimDress() {
        List<ReferenceGarment> wardrobe = List.of(
                new ReferenceGarment("Mohito", GarmentCategory.DRESS, StandardSize.M, FitFeedback.SLIGHTLY_TIGHT),
                new ReferenceGarment("Reserved", GarmentCategory.TOP, StandardSize.M, FitFeedback.PERFECT),
                new ReferenceGarment("Mohito", GarmentCategory.BLAZER, StandardSize.M, FitFeedback.PERFECT)
        );
        TargetProduct rigidSlimDress = new TargetProduct(
                "Mohito", "Sukienka ołówkowa", GarmentCategory.DRESS, GarmentCut.SLIM, FabricStretch.NONE
        );

        FitRecommendation result = engine.recommend(wardrobe, FitPreference.REGULAR, rigidSlimDress);

        assertEquals(StandardSize.L, result.recommendedSize());
        assertFalse(result.riskNotes().isEmpty());
        assertTrue(result.riskNotes().stream().anyMatch(note -> note.contains("Brak elastanu")));
    }

    @Test
    void lowersConfidenceAndWarnsForUnknownBrandAndSmallWardrobe() {
        List<ReferenceGarment> wardrobe = List.of(
                new ReferenceGarment("Mohito", GarmentCategory.TOP, StandardSize.S, FitFeedback.PERFECT)
        );
        TargetProduct unknownBrandDress = new TargetProduct(
                "LocalBoutique", "Sukienka letnia", GarmentCategory.DRESS, GarmentCut.REGULAR, FabricStretch.LOW
        );

        FitRecommendation result = engine.recommend(wardrobe, FitPreference.REGULAR, unknownBrandDress);

        assertTrue(result.confidencePercent() < 60);
        assertEquals(ConfidenceLevel.LOW, result.confidenceLevel());
        assertFalse(result.primaryFitDescription().contains("pewne"));
        assertTrue(result.riskNotes().stream().anyMatch(note -> note.contains("Nieznana marka")));
        assertTrue(result.riskNotes().stream().anyMatch(note -> note.contains("Mała liczba ubrań")));
    }

    @Test
    void accountsForOversizeCutAndRelaxedOrFittedPreference() {
        List<ReferenceGarment> wardrobe = List.of(
                new ReferenceGarment("Mohito", GarmentCategory.TOP, StandardSize.M, FitFeedback.PERFECT),
                new ReferenceGarment("Reserved", GarmentCategory.TOP, StandardSize.M, FitFeedback.PERFECT),
                new ReferenceGarment("Mohito", GarmentCategory.DRESS, StandardSize.M, FitFeedback.PERFECT)
        );
        TargetProduct oversizeShirt = new TargetProduct(
                "Mohito", "Koszula oversize", GarmentCategory.TOP, GarmentCut.OVERSIZE, FabricStretch.LOW
        );

        FitRecommendation fittedResult = engine.recommend(wardrobe, FitPreference.FITTED, oversizeShirt);

        assertEquals(StandardSize.S, fittedResult.recommendedSize());
        assertEquals(StandardSize.M, fittedResult.getAlternativeSize().orElse(null));
        assertNotNull(fittedResult.primaryFitDescription());
        assertNotNull(fittedResult.alternativeFitDescription());
        assertTrue(fittedResult.alternativeFitDescription().contains("luźniejsze"));
    }

    @Test
    void incorporatesFitAreaAndLearnedHistorySignals() {
        List<ReferenceGarment> wardrobe = List.of(
                new ReferenceGarment("Mohito", GarmentCategory.DRESS, StandardSize.M, FitFeedback.SLIGHTLY_TIGHT, FitArea.HIPS),
                new ReferenceGarment("Reserved", GarmentCategory.TOP, StandardSize.M, FitFeedback.PERFECT)
        );
        List<ReferenceGarment> history = List.of(
                new ReferenceGarment("Mohito", GarmentCategory.DRESS, StandardSize.M, FitFeedback.PERFECT)
        );
        TargetProduct target = new TargetProduct(
                "Mohito", "Sukienka", GarmentCategory.DRESS, GarmentCut.SLIM, FabricStretch.NONE
        );

        FitRecommendation result = engine.recommend(wardrobe, history, FitPreference.REGULAR, target);

        assertEquals(StandardSize.L, result.recommendedSize());
        assertTrue(result.riskNotes().stream().anyMatch(note -> note.contains("w biodrach")));
        assertTrue(result.riskNotes().stream().anyMatch(note -> note.contains("historię")));
    }

    @Test
    void infersBodyTypeAndGivesLengthAndStyleAdvice() {
        List<ReferenceGarment> wardrobe = List.of(
                new ReferenceGarment("Mohito", GarmentCategory.DRESS, StandardSize.M, FitFeedback.SLIGHTLY_TIGHT, FitArea.HIPS),
                new ReferenceGarment("Reserved", GarmentCategory.TOP, StandardSize.M, FitFeedback.PERFECT),
                new ReferenceGarment("Zara", GarmentCategory.BLAZER, StandardSize.M, FitFeedback.PERFECT)
        );
        UserProfile profile = new UserProfile(160, BodyType.UNKNOWN);
        TargetProduct flaredDress = new TargetProduct(
                "Mohito", "Sukienka rozkloszowana", GarmentCategory.DRESS,
                GarmentCut.REGULAR, FabricStretch.LOW, GarmentSilhouette.FLARED_A_LINE, 176
        );

        FitRecommendation result = engine.recommend(wardrobe, List.of(), profile, FitPreference.REGULAR, flaredDress);
        List<String> bestChoices = engine.suggestBestClothingChoices(wardrobe, profile);

        assertNotNull(result.styleMatchAdvice());
        assertTrue(result.styleMatchAdvice().contains("biodrach"));
        assertNotNull(result.lengthAdvice());
        assertTrue(result.lengthAdvice().contains("dłuższe"));
        assertTrue(bestChoices.stream().anyMatch(s -> s.contains("rozkloszowane")));
        assertTrue(bestChoices.stream().anyMatch(s -> s.contains("160 cm")));
    }

    @Test
    void separatesUpperAndLowerBodySizes() {
        List<ReferenceGarment> wardrobe = List.of(
                new ReferenceGarment("Mohito", GarmentCategory.TOP, StandardSize.S, FitFeedback.PERFECT),
                new ReferenceGarment("Reserved", GarmentCategory.BLAZER, StandardSize.S, FitFeedback.PERFECT),
                new ReferenceGarment("Mohito", GarmentCategory.TROUSERS, StandardSize.M, FitFeedback.PERFECT),
                new ReferenceGarment("Zara", GarmentCategory.SKIRT, StandardSize.M, FitFeedback.PERFECT)
        );
        TargetProduct blazer = new TargetProduct(
                "Mohito", "Marynarka", GarmentCategory.BLAZER, GarmentCut.REGULAR, FabricStretch.LOW
        );
        TargetProduct trousers = new TargetProduct(
                "Mohito", "Spodnie", GarmentCategory.TROUSERS, GarmentCut.REGULAR, FabricStretch.LOW
        );
        TargetProduct pencilDress = new TargetProduct(
                "Mohito", "Sukienka ołówkowa", GarmentCategory.DRESS,
                GarmentCut.REGULAR, FabricStretch.LOW, GarmentSilhouette.FITTED_PENCIL, null
        );

        assertEquals(StandardSize.S, engine.recommend(wardrobe, FitPreference.REGULAR, blazer).recommendedSize());
        assertEquals(StandardSize.M, engine.recommend(wardrobe, FitPreference.REGULAR, trousers).recommendedSize());
        assertEquals(StandardSize.M, engine.recommend(wardrobe, FitPreference.REGULAR, pencilDress).recommendedSize());
    }

    @Test
    void usesBraSizeToSupportUpperBodyPredictionWhenWardrobeHasOnlyLowerItems() {
        List<ReferenceGarment> wardrobe = List.of(
                new ReferenceGarment("Mohito", GarmentCategory.TROUSERS, StandardSize.L, FitFeedback.PERFECT)
        );
        UserProfile profile = new UserProfile(165, BodyType.PEAR, new BraSize(70, BraCup.B));
        TargetProduct top = new TargetProduct(
                "Mohito", "Bluzka regular", GarmentCategory.TOP, GarmentCut.REGULAR, FabricStretch.LOW
        );

        FitRecommendation result = engine.recommend(wardrobe, List.of(), profile, FitPreference.REGULAR, top);

        assertEquals(StandardSize.S, result.recommendedSize());
        assertTrue(result.riskNotes().stream().anyMatch(n -> n.contains("70B")));
    }

    @Test
    void addsBustRiskNoteAndSizesUpForVeryFullBustOnRigidSlimBlazer() {
        List<ReferenceGarment> wardrobe = List.of(
                new ReferenceGarment("Mohito", GarmentCategory.TOP, StandardSize.M, FitFeedback.PERFECT),
                new ReferenceGarment("Reserved", GarmentCategory.BLAZER, StandardSize.M, FitFeedback.PERFECT)
        );
        UserProfile profile = new UserProfile(168, BodyType.HOURGLASS, new BraSize(75, BraCup.F));
        TargetProduct rigidBlazer = new TargetProduct(
                "Mohito", "Marynarka taliowana", GarmentCategory.BLAZER, GarmentCut.SLIM, FabricStretch.NONE
        );
        TargetProduct trousers = new TargetProduct(
                "Mohito", "Spodnie", GarmentCategory.TROUSERS, GarmentCut.SLIM, FabricStretch.NONE
        );

        FitRecommendation blazerRec = engine.recommend(wardrobe, List.of(), profile, FitPreference.REGULAR, rigidBlazer);
        FitRecommendation trousersRec = engine.recommend(wardrobe, List.of(), profile, FitPreference.REGULAR, trousers);

        assertEquals(StandardSize.L, blazerRec.recommendedSize());
        assertTrue(blazerRec.riskNotes().stream().anyMatch(n -> n.contains("miseczce F")));
        assertFalse(trousersRec.riskNotes().stream().anyMatch(n -> n.contains("miseczce F")));
    }

    @Test
    void formatsMenAdviceWithoutWomenSpecificTerms() {
        List<ReferenceGarment> wardrobe = List.of(
                new ReferenceGarment("Zara", GarmentCategory.TOP, StandardSize.L, FitFeedback.PERFECT)
        );
        UserProfile menProfile = new UserProfile(190, BodyType.INVERTED_TRIANGLE, null, GenderMode.MEN);
        TargetProduct shirt = new TargetProduct(
                "Zara", "Koszula", GarmentCategory.TOP, GarmentCut.SLIM, FabricStretch.NONE,
                GarmentSilhouette.FITTED_PENCIL, 184
        );

        FitRecommendation rec = engine.recommend(wardrobe, List.of(), menProfile, FitPreference.REGULAR, shirt);
        List<String> bestChoices = engine.suggestBestClothingChoices(wardrobe, menProfile);

        assertTrue(rec.styleMatchAdvice().contains("klatce"));
        assertFalse(rec.styleMatchAdvice().contains("biuście"));
        assertTrue(rec.lengthAdvice().contains("Model ze sklepu"));
        assertTrue(bestChoices.stream().anyMatch(s -> s.contains("Tall") || s.contains("L34/L36")));
        assertTrue(bestChoices.stream().noneMatch(s -> s.toLowerCase().contains("sukien")));
    }

    @Test
    void sizesUpSlimTrousersWhenReferenceTrousersAreWideLeg() {
        List<ReferenceGarment> wardrobe = List.of(
                new ReferenceGarment(
                        "Mohito", GarmentCategory.TROUSERS, StandardSize.M,
                        FitFeedback.PERFECT, FitArea.GENERAL, TrouserFit.WIDE_LEG
                )
        );
        TargetProduct slimJeans = new TargetProduct(
                "Mohito", "Jeansy skinny", GarmentCategory.TROUSERS, GarmentCut.SLIM, FabricStretch.LOW
        );

        FitRecommendation rec = engine.recommend(wardrobe, FitPreference.REGULAR, slimJeans);

        assertEquals(StandardSize.L, rec.recommendedSize());
        assertTrue(rec.riskNotes().stream().anyMatch(n -> n.contains("wide-leg")));
    }

    @Test
    void returnsSkipHighRiskVerdictForRigidSlimGarmentWithProfileConflict() {
        List<ReferenceGarment> wardrobe = List.of(
                new ReferenceGarment("Mohito", GarmentCategory.TOP, StandardSize.M, FitFeedback.PERFECT),
                new ReferenceGarment("Reserved", GarmentCategory.BLAZER, StandardSize.M, FitFeedback.PERFECT)
        );
        UserProfile profile = new UserProfile(168, BodyType.HOURGLASS, new BraSize(75, BraCup.E));
        TargetProduct rigidSlimBlazer = new TargetProduct(
                "Mohito", "Marynarka slim", GarmentCategory.BLAZER, GarmentCut.SLIM, FabricStretch.NONE
        );
        TargetProduct stretchyWrapDress = new TargetProduct(
                "Mohito", "Sukienka kopertowa", GarmentCategory.DRESS, GarmentCut.REGULAR, FabricStretch.HIGH
        );

        FitRecommendation risky = engine.recommend(wardrobe, List.of(), profile, FitPreference.REGULAR, rigidSlimBlazer);
        FitRecommendation safe = engine.recommend(wardrobe, List.of(), profile, FitPreference.REGULAR, stretchyWrapDress);

        assertEquals(FitDecisionVerdict.SKIP_HIGH_RISK, risky.decisionVerdict());
        assertTrue(risky.verdictHeadline().contains("odpuść"));
        assertEquals(FitDecisionVerdict.TRY_TWO_SIZES, safe.decisionVerdict());
    }

    @Test
    void warnsAndAdjustsWhenWardrobeIsStretchyFlaredAndTargetIsRigidSlim() {
        List<ReferenceGarment> wardrobe = List.of(
                new ReferenceGarment(
                        "Mohito", GarmentCategory.DRESS, StandardSize.M, FitFeedback.PERFECT,
                        FitArea.GENERAL, null, GarmentSilhouette.FLARED_A_LINE, FabricStretch.HIGH, GarmentLength.SHORT
                )
        );
        TargetProduct rigidPencilDress = new TargetProduct(
                "Mohito", "Sukienka ołówkowa", GarmentCategory.DRESS, GarmentCut.SLIM, FabricStretch.NONE
        );

        FitRecommendation rec = engine.recommend(wardrobe, FitPreference.REGULAR, rigidPencilDress);

        assertEquals(StandardSize.L, rec.recommendedSize());
        assertTrue(rec.riskNotes().stream().anyMatch(n -> n.contains("elastyczne lub luźniejsze fasony")));
    }
}
