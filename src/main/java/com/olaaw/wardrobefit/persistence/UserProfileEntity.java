package com.olaaw.wardrobefit.persistence;

import com.olaaw.wardrobefit.model.BodyType;
import com.olaaw.wardrobefit.model.UserProfile;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Persisted user profile storing height and optional body type.
 */
@Entity
@Table(name = "user_profile")
public class UserProfileEntity {

    @Id
    private Long id = 1L;

    private Integer heightCm;

    @Enumerated(EnumType.STRING)
    private BodyType bodyType = BodyType.UNKNOWN;

    protected UserProfileEntity() {
    }

    public UserProfileEntity(Integer heightCm, BodyType bodyType) {
        this.id = 1L;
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
