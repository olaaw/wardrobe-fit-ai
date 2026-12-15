package com.olaaw.wardrobefit.api;

import com.olaaw.wardrobefit.ai.ProductDescriptionParser;
import com.olaaw.wardrobefit.ai.SmartProductDescriptionParser;
import com.olaaw.wardrobefit.model.FabricStretch;
import com.olaaw.wardrobefit.model.FitArea;
import com.olaaw.wardrobefit.model.FitFeedback;
import com.olaaw.wardrobefit.model.FitPreference;
import com.olaaw.wardrobefit.model.FitRecommendation;
import com.olaaw.wardrobefit.model.GarmentCategory;
import com.olaaw.wardrobefit.model.GarmentCut;
import com.olaaw.wardrobefit.model.ReferenceGarment;
import com.olaaw.wardrobefit.model.TargetProduct;
import com.olaaw.wardrobefit.model.UserProfile;
import com.olaaw.wardrobefit.persistence.RecommendationHistoryEntity;
import com.olaaw.wardrobefit.persistence.RecommendationHistoryRepository;
import com.olaaw.wardrobefit.persistence.UserProfileEntity;
import com.olaaw.wardrobefit.persistence.UserProfileRepository;
import com.olaaw.wardrobefit.persistence.WardrobeItemEntity;
import com.olaaw.wardrobefit.persistence.WardrobeItemRepository;
import com.olaaw.wardrobefit.service.FitRecommendationEngine;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private final WardrobeItemRepository wardrobeRepository;
    private final RecommendationHistoryRepository historyRepository;
    private final UserProfileRepository profileRepository;
    private final FitRecommendationEngine engine;
    private final ProductDescriptionParser descriptionParser;

    public RecommendationController(
            WardrobeItemRepository wardrobeRepository,
            RecommendationHistoryRepository historyRepository,
            UserProfileRepository profileRepository,
            FitRecommendationEngine engine,
            ProductDescriptionParser descriptionParser
    ) {
        this.wardrobeRepository = wardrobeRepository;
        this.historyRepository = historyRepository;
        this.profileRepository = profileRepository;
        this.engine = engine;
        this.descriptionParser = descriptionParser;
    }

    @PostMapping
    public RecommendationResponse recommend(
            @RequestHeader(value = VisitorContext.HEADER_NAME, required = false) String visitorHeader,
            @RequestBody RecommendationRequest request
    ) {
        String visitorId = VisitorContext.resolveVisitorId(visitorHeader);
        List<ReferenceGarment> wardrobe = wardrobeRepository.findAllByVisitorIdOrderByCreatedAtDesc(visitorId)
                .stream()
                .map(WardrobeItemEntity::toDomain)
                .toList();

        if (wardrobe.isEmpty()) {
            throw new IllegalArgumentException("Najpierw dodaj przynajmniej 1 ubranie ze swojej szafy.");
        }

        List<ReferenceGarment> learnedHistory = historyRepository.findAllByVisitorIdOrderByCreatedAtDesc(visitorId)
                .stream()
                .map(this::toLearnedSignal)
                .filter(Objects::nonNull)
                .toList();

        UserProfile userProfile = profileRepository.findByVisitorId(visitorId)
                .map(UserProfileEntity::toDomain)
                .orElse(UserProfile.defaultProfile());

        TargetProduct target = resolveTargetProduct(request);
        FitPreference preference = request.preference() != null ? request.preference() : FitPreference.REGULAR;

        FitRecommendation recommendation = engine.recommend(wardrobe, learnedHistory, userProfile, preference, target);

        RecommendationHistoryEntity saved = historyRepository.save(new RecommendationHistoryEntity(
                visitorId,
                target.brand(),
                target.name(),
                target.category(),
                target.cut(),
                target.stretch(),
                recommendation.recommendedSize(),
                recommendation.alternativeSize(),
                recommendation.confidencePercent(),
                recommendation.confidenceLevel()
        ));

        String parserMode = (descriptionParser instanceof SmartProductDescriptionParser smart && smart.isAiEnabled())
                ? "AI_LLM"
                : "RULE_BASED";

        return new RecommendationResponse(saved.getId(), target, recommendation, parserMode);
    }

    @GetMapping("/history")
    public List<RecommendationHistoryEntity> history(
            @RequestHeader(value = VisitorContext.HEADER_NAME, required = false) String visitorHeader
    ) {
        String visitorId = VisitorContext.resolveVisitorId(visitorHeader);
        return historyRepository.findAllByVisitorIdOrderByCreatedAtDesc(visitorId);
    }

    @PatchMapping("/{id}/outcome")
    public RecommendationHistoryEntity updateOutcome(
            @RequestHeader(value = VisitorContext.HEADER_NAME, required = false) String visitorHeader,
            @PathVariable Long id,
            @Valid @RequestBody OutcomeUpdateRequest request
    ) {
        String visitorId = VisitorContext.resolveVisitorId(visitorHeader);
        RecommendationHistoryEntity entity = historyRepository.findByIdAndVisitorId(id, visitorId)
                .orElseThrow(() -> new EntityNotFoundException("Recommendation not found: " + id));
        entity.setActualOutcome(request.outcome().trim());
        return historyRepository.save(entity);
    }

    private ReferenceGarment toLearnedSignal(RecommendationHistoryEntity entry) {
        if (entry.getActualOutcome() == null) {
            return null;
        }
        FitFeedback feedback = switch (entry.getActualOutcome().toUpperCase()) {
            case "PASUJE" -> FitFeedback.PERFECT;
            case "ZA_CIASNE" -> FitFeedback.TOO_TIGHT;
            case "ZA_LUZNE" -> FitFeedback.TOO_LOOSE;
            default -> null;
        };
        if (feedback == null) {
            return null;
        }
        return new ReferenceGarment(
                entry.getTargetBrand(),
                entry.getCategory(),
                entry.getRecommendedSize(),
                feedback,
                FitArea.GENERAL
        );
    }

    private TargetProduct resolveTargetProduct(RecommendationRequest request) {
        if (request.rawDescription() != null && !request.rawDescription().isBlank()) {
            return descriptionParser.parse(request.rawDescription());
        }

        return new TargetProduct(
                request.brand(),
                request.name() != null && !request.name().isBlank() ? request.name() : "Produkt ze sklepu",
                request.category() != null ? request.category() : GarmentCategory.TOP,
                request.cut() != null ? request.cut() : GarmentCut.REGULAR,
                request.stretch() != null ? request.stretch() : FabricStretch.LOW,
                request.silhouette(),
                request.modelHeightCm()
        );
    }
}
