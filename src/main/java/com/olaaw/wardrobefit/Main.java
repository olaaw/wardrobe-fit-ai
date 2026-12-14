package com.olaaw.wardrobefit;

import com.olaaw.wardrobefit.model.FabricStretch;
import com.olaaw.wardrobefit.model.FitFeedback;
import com.olaaw.wardrobefit.model.FitPreference;
import com.olaaw.wardrobefit.model.FitRecommendation;
import com.olaaw.wardrobefit.model.GarmentCategory;
import com.olaaw.wardrobefit.model.GarmentCut;
import com.olaaw.wardrobefit.model.ReferenceGarment;
import com.olaaw.wardrobefit.model.StandardSize;
import com.olaaw.wardrobefit.model.TargetProduct;
import com.olaaw.wardrobefit.service.BrandSizingRegistry;
import com.olaaw.wardrobefit.service.FitRecommendationEngine;

import java.util.List;

/**
 * Console demo showing how Wardrobe Fit AI predicts sizes without body measurements.
 */
public class Main {

    public static void main(String[] args) {
        FitRecommendationEngine engine = new FitRecommendationEngine(new BrandSizingRegistry());

        List<ReferenceGarment> wardrobe = List.of(
                new ReferenceGarment("Zara", GarmentCategory.DRESS, StandardSize.M, FitFeedback.SLIGHTLY_TIGHT),
                new ReferenceGarment("Reserved", GarmentCategory.TOP, StandardSize.M, FitFeedback.PERFECT),
                new ReferenceGarment("Mohito", GarmentCategory.BLAZER, StandardSize.M, FitFeedback.PERFECT)
        );

        TargetProduct fittedDress = new TargetProduct(
                "Mohito",
                "Dopasowana sukienka ołówkowa bez elastanu",
                GarmentCategory.DRESS,
                GarmentCut.SLIM,
                FabricStretch.NONE
        );

        TargetProduct oversizeShirt = new TargetProduct(
                "Mohito",
                "Koszula oversize bawełniana",
                GarmentCategory.TOP,
                GarmentCut.OVERSIZE,
                FabricStretch.LOW
        );

        printResult(fittedDress, engine.recommend(wardrobe, FitPreference.REGULAR, fittedDress));
        printResult(oversizeShirt, engine.recommend(wardrobe, FitPreference.REGULAR, oversizeShirt));
    }

    private static void printResult(TargetProduct product, FitRecommendation recommendation) {
        System.out.println("=== " + product.brand() + " — " + product.name() + " ===");
        System.out.println("Rekomendowany rozmiar: " + recommendation.recommendedSize()
                + recommendation.getAlternativeSize().map(alt -> " (alternatywa: " + alt + ")").orElse(""));
        System.out.println("Pewność: " + recommendation.confidencePercent()
                + "% [" + recommendation.confidenceLevel() + "]");
        if (!recommendation.riskNotes().isEmpty()) {
            System.out.println("Uwagi:");
            recommendation.riskNotes().forEach(note -> System.out.println("  - " + note));
        }
        System.out.println();
    }
}
