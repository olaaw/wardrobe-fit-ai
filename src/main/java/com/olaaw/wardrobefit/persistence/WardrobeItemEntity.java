package com.olaaw.wardrobefit.persistence;

import com.olaaw.wardrobefit.model.FitFeedback;
import com.olaaw.wardrobefit.model.GarmentCategory;
import com.olaaw.wardrobefit.model.ReferenceGarment;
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

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected WardrobeItemEntity() {
    }

    public WardrobeItemEntity(String brand, GarmentCategory category, StandardSize size, FitFeedback fitFeedback) {
        this.brand = brand;
        this.category = category;
        this.size = size;
        this.fitFeedback = fitFeedback;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public ReferenceGarment toDomain() {
        return new ReferenceGarment(brand, category, size, fitFeedback);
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

    public Instant getCreatedAt() {
        return createdAt;
    }
}
