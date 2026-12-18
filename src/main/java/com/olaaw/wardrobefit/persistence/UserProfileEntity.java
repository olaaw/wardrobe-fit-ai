package com.olaaw.wardrobefit.persistence;

import com.olaaw.wardrobefit.model.BodyType;
import com.olaaw.wardrobefit.model.BraCup;
import com.olaaw.wardrobefit.model.BraSize;
import com.olaaw.wardrobefit.model.ColorSeason;
import com.olaaw.wardrobefit.model.ColorUndertone;
import com.olaaw.wardrobefit.model.GenderMode;
import com.olaaw.wardrobefit.model.UserProfile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Persisted user profile storing height, optional body type, bra size,
 * optional body measurements (cm), and optional color profile.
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

    private Integer braBandEu;

    @Enumerated(EnumType.STRING)
    private BraCup braCup;

    @Enumerated(EnumType.STRING)
    @Column(name = "gender_mode", nullable = false, length = 16)
    private GenderMode genderMode = GenderMode.WOMEN;

    @Column(name = "bust_cm")
    private Integer bustCm;

    @Column(name = "waist_cm")
    private Integer waistCm;

    @Column(name = "hips_cm")
    private Integer hipsCm;

    @Enumerated(EnumType.STRING)
    @Column(name = "color_undertone", nullable = false, length = 16)
    private ColorUndertone colorUndertone = ColorUndertone.UNKNOWN;

    @Enumerated(EnumType.STRING)
    @Column(name = "color_season", nullable = false, length = 16)
    private ColorSeason colorSeason = ColorSeason.UNKNOWN;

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
        BraSize braSize = (braBandEu != null && braCup != null)
                ? new BraSize(braBandEu, braCup)
                : null;
        return new UserProfile(
                heightCm,
                bodyType != null ? bodyType : BodyType.UNKNOWN,
                braSize,
                genderMode != null ? genderMode : GenderMode.WOMEN,
                bustCm,
                waistCm,
                hipsCm,
                colorUndertone != null ? colorUndertone : ColorUndertone.UNKNOWN,
                colorSeason != null ? colorSeason : ColorSeason.UNKNOWN
        );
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

    public Integer getBraBandEu() {
        return braBandEu;
    }

    public void setBraBandEu(Integer braBandEu) {
        this.braBandEu = braBandEu;
    }

    public BraCup getBraCup() {
        return braCup;
    }

    public void setBraCup(BraCup braCup) {
        this.braCup = braCup;
    }

    public GenderMode getGenderMode() {
        return genderMode != null ? genderMode : GenderMode.WOMEN;
    }

    public void setGenderMode(GenderMode genderMode) {
        this.genderMode = genderMode != null ? genderMode : GenderMode.WOMEN;
    }

    public Integer getBustCm() {
        return bustCm;
    }

    public void setBustCm(Integer bustCm) {
        this.bustCm = bustCm;
    }

    public Integer getWaistCm() {
        return waistCm;
    }

    public void setWaistCm(Integer waistCm) {
        this.waistCm = waistCm;
    }

    public Integer getHipsCm() {
        return hipsCm;
    }

    public void setHipsCm(Integer hipsCm) {
        this.hipsCm = hipsCm;
    }

    public ColorUndertone getColorUndertone() {
        return colorUndertone != null ? colorUndertone : ColorUndertone.UNKNOWN;
    }

    public void setColorUndertone(ColorUndertone colorUndertone) {
        this.colorUndertone = colorUndertone != null ? colorUndertone : ColorUndertone.UNKNOWN;
    }

    public ColorSeason getColorSeason() {
        return colorSeason != null ? colorSeason : ColorSeason.UNKNOWN;
    }

    public void setColorSeason(ColorSeason colorSeason) {
        this.colorSeason = colorSeason != null ? colorSeason : ColorSeason.UNKNOWN;
    }
}
