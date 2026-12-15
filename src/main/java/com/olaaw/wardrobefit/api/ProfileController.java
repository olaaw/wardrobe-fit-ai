package com.olaaw.wardrobefit.api;

import com.olaaw.wardrobefit.model.BodyType;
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
        return new ProfileResponse(profile.heightCm(), profile.bodyType(), bestCuts);
    }

    @PutMapping
    public ProfileResponse updateProfile(
            @RequestHeader(value = VisitorContext.HEADER_NAME, required = false) String visitorHeader,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        String visitorId = VisitorContext.resolveVisitorId(visitorHeader);
        UserProfile validated = new UserProfile(request.heightCm(), request.bodyType());
        UserProfileEntity entity = profileRepository.findByVisitorId(visitorId)
                .orElse(new UserProfileEntity(visitorId, validated.heightCm(), validated.bodyType()));
        entity.setHeightCm(validated.heightCm());
        entity.setBodyType(validated.bodyType());
        profileRepository.save(entity);

        return new ProfileResponse(validated.heightCm(), validated.bodyType(), computeBestCuts(visitorId, validated));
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
            BodyType bodyType
    ) {
    }

    public record ProfileResponse(Integer heightCm, BodyType bodyType, List<String> bestClothingChoices) {
    }
}
