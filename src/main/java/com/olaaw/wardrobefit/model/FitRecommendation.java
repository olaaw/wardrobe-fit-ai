package com.olaaw.wardrobefit.model;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Result of size prediction including clear comfort comparison,
 * body/style match advice, height length guidance, color match advice, and risk notes.
 */
public record FitRecommendation(
        StandardSize recommendedSize,
        StandardSize alternativeSize,
        int confidencePercent,
        ConfidenceLevel confidenceLevel,
        FitDecisionVerdict decisionVerdict,
        String verdictHeadline,
        String primaryFitDescription,
        String alternativeFitDescription,
        String styleMatchAdvice,
        String lengthAdvice,
        String colorAdvice,
        List<String> riskNotes
) {
    public FitRecommendation(
            StandardSize recommendedSize,
            StandardSize alternativeSize,
            int confidencePercent,
            ConfidenceLevel confidenceLevel,
            FitDecisionVerdict decisionVerdict,
            String verdictHeadline,
            String primaryFitDescription,
            String alternativeFitDescription,
            String styleMatchAdvice,
            String lengthAdvice,
            List<String> riskNotes
    ) {
        this(
                recommendedSize,
                alternativeSize,
                confidencePercent,
                confidenceLevel,
                decisionVerdict,
                verdictHeadline,
                primaryFitDescription,
                alternativeFitDescription,
                styleMatchAdvice,
                lengthAdvice,
                null,
                riskNotes
        );
    }

    public FitRecommendation {
        Objects.requireNonNull(recommendedSize, "Recommended size cannot be null");
        Objects.requireNonNull(confidenceLevel, "Confidence level cannot be null");
        Objects.requireNonNull(decisionVerdict, "Decision verdict cannot be null");
        Objects.requireNonNull(riskNotes, "Risk notes cannot be null");
        if (confidencePercent < 0 || confidencePercent > 100) {
            throw new IllegalArgumentException("Confidence percent must be between 0 and 100");
        }
        riskNotes = List.copyOf(riskNotes);
    }

    public Optional<StandardSize> getAlternativeSize() {
        return Optional.ofNullable(alternativeSize);
    }
}
