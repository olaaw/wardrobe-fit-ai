package com.olaaw.wardrobefit.persistence;

import com.olaaw.wardrobefit.model.BodyType;
import com.olaaw.wardrobefit.model.UserProfile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Persisted user profile storing height and optional body type.
 */
@Entity
@Table(name = "user_profile")
public class UserProfileEntity {

    @Id
    private Long id = 1L;

    @Column(name = "visitor_id", nullable = false, length = 64, unique = true)
    private String visitorId = "default";

    private Integer heightCm;

    @Enumerated(EnumType.STRING)
    private BodyType bodyType = BodyType.UNKNOWN;

    protected UserProfileEntity() {
    }

    public UserProfileEntity(Integer heightCm, BodyType bodyType) {
        this("default", heightCm, bodyType);
    }

    public UserProfileEntity(String visitorId, Integer heightCm, BodyType bodyType) {
        this.visitorId = (visitorId == null || visitorId.isBlank()) ? "default" : visitorId;
        this.id = "default".equals(this.visitorId)
                ? 1L
                : ThreadLocalRandom.current().nextLong(2L, 9_000_000_000L);
        this.heightCm = heightCm;
        this.bodyType = bodyType != null ? bodyType : BodyType.UNKNOWN;
    }

    public UserProfile toDomain() {
        return new UserProfile(heightCm, bodyType != null ? bodyType : BodyType.UNKNOWN);
    }

    public Long getId() {
        return id;
    }

    public Integer getHeightCm() {
        return heightCm;
    }

    public void setHeightCm(Integer heightCm) {
        this.heightCm = heightCm;
    }

    public BodyType getBodyType() {
        return bodyType != null ? bodyType : BodyType.UNKNOWN;
    }

    public void setBodyType(BodyType bodyType) {
        this.bodyType = bodyType != null ? bodyType : BodyType.UNKNOWN;
    }
}
