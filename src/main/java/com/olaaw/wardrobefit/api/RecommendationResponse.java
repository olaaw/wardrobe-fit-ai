package com.olaaw.wardrobefit.api;

import com.olaaw.wardrobefit.model.FitRecommendation;
import com.olaaw.wardrobefit.model.TargetProduct;

public record RecommendationResponse(
        Long historyId,
        TargetProduct analyzedProduct,
        FitRecommendation recommendation,
        String parserMode
) {
}
