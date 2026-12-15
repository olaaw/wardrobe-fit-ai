package com.olaaw.wardrobefit.persistence;

import com.olaaw.wardrobefit.model.ConfidenceLevel;
import com.olaaw.wardrobefit.model.FabricStretch;
import com.olaaw.wardrobefit.model.GarmentCategory;
import com.olaaw.wardrobefit.model.GarmentCut;
import com.olaaw.wardrobefit.model.StandardSize;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Persisted sizing recommendation with optional real-world fit outcome for tracking accuracy.
 */
@Entity
@Table(name = "recommendation_history")
public class RecommendationHistoryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String targetBrand;

    @Column(nullable = false)
    private String targetName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GarmentCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GarmentCut cut;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FabricStretch stretch;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StandardSize recommendedSize;

    @Enumerated(EnumType.STRING)
    private StandardSize alternativeSize;

    @Column(nullable = false)
    private int confidencePercent;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ConfidenceLevel confidenceLevel;

    private String actualOutcome;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "visitor_id", nullable = false, length = 64)
    private String visitorId = "default";

    protected RecommendationHistoryEntity() {
    }

    public RecommendationHistoryEntity(
            String targetBrand,
            String targetName,
            GarmentCategory category,
            GarmentCut cut,
            FabricStretch stretch,
            StandardSize recommendedSize,
            StandardSize alternativeSize,
            int confidencePercent,
            ConfidenceLevel confidenceLevel
    ) {
        this("default", targetBrand, targetName, category, cut, stretch,
                recommendedSize, alternativeSize, confidencePercent, confidenceLevel);
    }

    public RecommendationHistoryEntity(
            String visitorId,
            String targetBrand,
            String targetName,
            GarmentCategory category,
            GarmentCut cut,
            FabricStretch stretch,
            StandardSize recommendedSize,
            StandardSize alternativeSize,
            int confidencePercent,
            ConfidenceLevel confidenceLevel
    ) {
        this.visitorId = (visitorId == null || visitorId.isBlank()) ? "default" : visitorId;
        this.targetBrand = targetBrand;
        this.targetName = targetName;
        this.category = category;
        this.cut = cut;
        this.stretch = stretch;
        this.recommendedSize = recommendedSize;
        this.alternativeSize = alternativeSize;
        this.confidencePercent = confidencePercent;
        this.confidenceLevel = confidenceLevel;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getTargetBrand() {
        return targetBrand;
    }

    public String getTargetName() {
        return targetName;
    }

    public GarmentCategory getCategory() {
        return category;
    }

    public GarmentCut getCut() {
        return cut;
    }

    public FabricStretch getStretch() {
        return stretch;
    }

    public StandardSize getRecommendedSize() {
        return recommendedSize;
    }

    public StandardSize getAlternativeSize() {
        return alternativeSize;
    }

    public int getConfidencePercent() {
        return confidencePercent;
    }

    public ConfidenceLevel getConfidenceLevel() {
        return confidenceLevel;
    }

    public String getActualOutcome() {
        return actualOutcome;
    }

    public void setActualOutcome(String actualOutcome) {
        this.actualOutcome = actualOutcome;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
