package com.olaaw.wardrobefit.ai;

/**
 * Extracts structured garment attributes from a clothing tag photo or store screenshot.
 */
public interface GarmentVisionAnalyzer {

    GarmentVisionResult analyze(byte[] imageBytes, String contentType, String hint);

    boolean isAiEnabled();
}
