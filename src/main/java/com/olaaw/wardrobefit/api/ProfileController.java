package com.olaaw.wardrobefit.api;

import com.olaaw.wardrobefit.model.BodyType;
import com.olaaw.wardrobefit.model.BraCup;
import com.olaaw.wardrobefit.model.BraSize;
import com.olaaw.wardrobefit.model.ColorSeason;
import com.olaaw.wardrobefit.model.ColorUndertone;
import com.olaaw.wardrobefit.model.GenderMode;
import com.olaaw.wardrobefit.model.ReferenceGarment;
import com.olaaw.wardrobefit.model.UserProfile;
import com.olaaw.wardrobefit.persistence.UserProfileEntity;
import com.olaaw.wardrobefit.persistence.UserProfileRepository;
import com.olaaw.wardrobefit.persistence.WardrobeItemEntity;
import com.olaaw.wardrobefit.persistence.WardrobeItemRepository;
import com.olaaw.wardrobefit.service.FitRecommendationEngine;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final UserProfileRepository profileRepository;
    private final WardrobeItemRepository wardrobeRepository;
    private final FitRecommendationEngine engine;

    public ProfileController(
            UserProfileRepository profileRepository,
            WardrobeItemRepository wardrobeRepository,
            FitRecommendationEngine engine
    ) {
        this.profileRepository = profileRepository;
        this.wardrobeRepository = wardrobeRepository;
        this.engine = engine;
    }

    @GetMapping
    public ProfileResponse getProfile(
            @RequestHeader(value = VisitorContext.HEADER_NAME, required = false) String visitorHeader
    ) {
        String visitorId = VisitorContext.resolveVisitorId(visitorHeader);
        UserProfile profile = loadDomainProfile(visitorId);
        List<String> bestCuts = computeBestCuts(visitorId, profile);
        return toResponse(profile, bestCuts);
    }

    @PutMapping
    public ProfileResponse updateProfile(
            @RequestHeader(value = VisitorContext.HEADER_NAME, required = false) String visitorHeader,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        String visitorId = VisitorContext.resolveVisitorId(visitorHeader);
        if ((request.braBandEu() == null) != (request.braCup() == null)) {
            throw new IllegalArgumentException(
                    "Podaj zarówno obwód pod biustem, jak i miseczkę (albo zostaw oba pola puste)."
            );
        }
        GenderMode mode = request.genderMode() != null ? request.genderMode() : GenderMode.WOMEN;
        BraSize braSize = (mode == GenderMode.WOMEN && request.braBandEu() != null)
                ? new BraSize(request.braBandEu(), request.braCup())
                : null;
        UserProfile validated = new UserProfile(
                request.heightCm(),
                request.bodyType(),
                braSize,
                mode,
                request.bustCm(),
                request.waistCm(),
                request.hipsCm(),
                request.colorUndertone(),
                request.colorSeason()
        );
        UserProfileEntity entity = profileRepository.findByVisitorId(visitorId)
                .orElse(new UserProfileEntity(visitorId, validated.heightCm(), validated.bodyType()));
        entity.setHeightCm(validated.heightCm());
        entity.setBodyType(validated.bodyType());
        entity.setGenderMode(validated.genderMode());
        entity.setBraBandEu(validated.braSize() != null ? validated.braSize().bandEu() : null);
        entity.setBraCup(validated.braSize() != null ? validated.braSize().cup() : null);
        entity.setBustCm(validated.bustCm());
        entity.setWaistCm(validated.waistCm());
        entity.setHipsCm(validated.hipsCm());
        entity.setColorUndertone(validated.colorUndertone());
        entity.setColorSeason(validated.colorSeason());
        profileRepository.save(entity);

        return toResponse(validated, computeBestCuts(visitorId, validated));
    }

    private ProfileResponse toResponse(UserProfile profile, List<String> bestCuts) {
        Integer bandEu = profile.braSize() != null ? profile.braSize().bandEu() : null;
        BraCup cup = profile.braSize() != null ? profile.braSize().cup() : null;
        return new ProfileResponse(
                profile.heightCm(),
                profile.bodyType(),
                bandEu,
                cup,
                profile.genderMode(),
                profile.bustCm(),
                profile.waistCm(),
                profile.hipsCm(),
                profile.colorUndertone(),
                profile.colorSeason(),
                bestCuts
        );
    }

    private UserProfile loadDomainProfile(String visitorId) {
        return profileRepository.findByVisitorId(visitorId)
                .map(UserProfileEntity::toDomain)
                .orElse(UserProfile.defaultProfile());
    }

    private List<String> computeBestCuts(String visitorId, UserProfile profile) {
        List<ReferenceGarment> wardrobe = wardrobeRepository.findAllByVisitorIdOrderByCreatedAtDesc(visitorId)
                .stream()
                .map(WardrobeItemEntity::toDomain)
                .toList();
        return engine.suggestBestClothingChoices(wardrobe, profile);
    }

    public record UpdateProfileRequest(
            @Min(value = 130, message = "Height must be between 130 and 220 cm")
            @Max(value = 220, message = "Height must be between 130 and 220 cm")
            Integer heightCm,
            BodyType bodyType,
            @Min(value = 60, message = "EU bra band must be between 60 and 105")
            @Max(value = 105, message = "EU bra band must be between 60 and 105")
            Integer braBandEu,
            BraCup braCup,
            GenderMode genderMode,
            @Min(value = 60, message = "Bust/chest must be between 60 and 170 cm")
            @Max(value = 170, message = "Bust/chest must be between 60 and 170 cm")
            Integer bustCm,
            @Min(value = 45, message = "Waist must be between 45 and 160 cm")
            @Max(value = 160, message = "Waist must be between 45 and 160 cm")
            Integer waistCm,
            @Min(value = 65, message = "Hips must be between 65 and 180 cm")
            @Max(value = 180, message = "Hips must be between 65 and 180 cm")
            Integer hipsCm,
            ColorUndertone colorUndertone,
            ColorSeason colorSeason
    ) {
    }

    public record ProfileResponse(
            Integer heightCm,
            BodyType bodyType,
            Integer braBandEu,
            BraCup braCup,
            GenderMode genderMode,
            Integer bustCm,
            Integer waistCm,
            Integer hipsCm,
            ColorUndertone colorUndertone,
            ColorSeason colorSeason,
            List<String> bestClothingChoices
    ) {
    }
}
