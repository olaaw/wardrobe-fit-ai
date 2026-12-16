package com.olaaw.wardrobefit.persistence;

import com.olaaw.wardrobefit.model.FabricStretch;
import com.olaaw.wardrobefit.model.FabricType;
import com.olaaw.wardrobefit.model.FitArea;
import com.olaaw.wardrobefit.model.FitFeedback;
import com.olaaw.wardrobefit.model.GarmentCategory;
import com.olaaw.wardrobefit.model.GarmentLength;
import com.olaaw.wardrobefit.model.GarmentSilhouette;
import com.olaaw.wardrobefit.model.ReferenceGarment;
import com.olaaw.wardrobefit.model.StandardSize;
import com.olaaw.wardrobefit.model.TrouserFit;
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
 * Persisted reference garment from the user's wardrobe.
 */
@Entity
@Table(name = "wardrobe_items")
public class WardrobeItemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String brand;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GarmentCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StandardSize size;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FitFeedback fitFeedback;

    @Enumerated(EnumType.STRING)
    private FitArea fitArea;

    @Enumerated(EnumType.STRING)
    @Column(name = "trouser_fit", length = 32)
    private TrouserFit trouserFit;

    @Enumerated(EnumType.STRING)
    @Column(name = "silhouette", length = 32)
    private GarmentSilhouette silhouette;

    @Enumerated(EnumType.STRING)
    @Column(name = "fabric_stretch", length = 32)
    private FabricStretch stretch;

    @Enumerated(EnumType.STRING)
    @Column(name = "fabric_type", length = 32)
    private FabricType fabricType;

    @Enumerated(EnumType.STRING)
    @Column(name = "garment_length", length = 32)
    private GarmentLength length;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "visitor_id", nullable = false, length = 64)
    private String visitorId = "default";

    @Column(name = "returned_due_to_fit", nullable = false)
    private boolean returnedDueToFit = false;

    protected WardrobeItemEntity() {
    }

    public WardrobeItemEntity(
            String brand,
            GarmentCategory category,
            StandardSize size,
            FitFeedback fitFeedback,
            FitArea fitArea
    ) {
        this("default", brand, category, size, fitFeedback, fitArea);
    }

    public WardrobeItemEntity(
            String visitorId,
            String brand,
            GarmentCategory category,
            StandardSize size,
            FitFeedback fitFeedback,
            FitArea fitArea
    ) {
        this.visitorId = (visitorId == null || visitorId.isBlank()) ? "default" : visitorId;
        this.brand = brand;
        this.category = category;
        this.size = size;
        this.fitFeedback = fitFeedback;
        this.fitArea = fitArea != null ? fitArea : FitArea.GENERAL;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
        if (this.fitArea == null) {
            this.fitArea = FitArea.GENERAL;
        }
    }

    public ReferenceGarment toDomain() {
        return new ReferenceGarment(
                brand,
                category,
                size,
                fitFeedback,
                fitArea != null ? fitArea : FitArea.GENERAL,
                category == GarmentCategory.TROUSERS ? trouserFit : null,
                silhouette,
                stretch,
                length
        );
    }

    public Long getId() {
        return id;
    }

    public String getBrand() {
        return brand;
    }

    public GarmentCategory getCategory() {
        return category;
    }

    public StandardSize getSize() {
        return size;
    }

    public FitFeedback getFitFeedback() {
        return fitFeedback;
    }

    public FitArea getFitArea() {
        return fitArea != null ? fitArea : FitArea.GENERAL;
    }

    public TrouserFit getTrouserFit() {
        return trouserFit;
    }

    public void setTrouserFit(TrouserFit trouserFit) {
        this.trouserFit = category == GarmentCategory.TROUSERS ? trouserFit : null;
    }

    public GarmentSilhouette getSilhouette() {
        return silhouette;
    }

    public void setSilhouette(GarmentSilhouette silhouette) {
        this.silhouette = silhouette;
    }

    public FabricStretch getStretch() {
        return stretch;
    }

    public void setStretch(FabricStretch stretch) {
        this.stretch = stretch;
    }

    public GarmentLength getLength() {
        return length;
    }

    public void setLength(GarmentLength length) {
        this.length = length;
    }

    public FabricType getFabricType() {
        return fabricType;
    }

    public void setFabricType(FabricType fabricType) {
        this.fabricType = fabricType;
        if (fabricType != null && this.stretch == null) {
            this.stretch = fabricType.getStretch();
        }
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getVisitorId() {
        return visitorId;
    }

    public boolean isReturnedDueToFit() {
        return returnedDueToFit;
    }

    public void setReturnedDueToFit(boolean returnedDueToFit) {
        this.returnedDueToFit = returnedDueToFit;
    }

    public void updateFit(FitFeedback fitFeedback, FitArea fitArea, Boolean returnedDueToFit) {
        this.fitFeedback = fitFeedback;
        if (fitArea != null) {
            this.fitArea = fitArea;
        } else if (fitFeedback == FitFeedback.PERFECT) {
            this.fitArea = FitArea.GENERAL;
        }
        if (returnedDueToFit != null) {
            this.returnedDueToFit = returnedDueToFit;
        } else if (fitFeedback == FitFeedback.PERFECT) {
            this.returnedDueToFit = false;
        }
    }
}
