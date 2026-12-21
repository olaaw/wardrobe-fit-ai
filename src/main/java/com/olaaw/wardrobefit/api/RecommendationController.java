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
import com.olaaw.wardrobefit.service.ColorStylistAdvisor;
import com.olaaw.wardrobefit.service.FitRecommendationEngine;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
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
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private final WardrobeItemRepository wardrobeRepository;
    private final RecommendationHistoryRepository historyRepository;
    private final UserProfileRepository profileRepository;
    private final FitRecommendationEngine engine;
    private final ProductDescriptionParser descriptionParser;
    private final GlobalBrandCalibrationService globalBrandCalibrationService;

    public RecommendationController(
            WardrobeItemRepository wardrobeRepository,
            RecommendationHistoryRepository historyRepository,
            UserProfileRepository profileRepository,
            FitRecommendationEngine engine,
            ProductDescriptionParser descriptionParser,
            GlobalBrandCalibrationService globalBrandCalibrationService
    ) {
        this.wardrobeRepository = wardrobeRepository;
        this.historyRepository = historyRepository;
        this.profileRepository = profileRepository;
        this.engine = engine;
        this.descriptionParser = descriptionParser;
        this.globalBrandCalibrationService = globalBrandCalibrationService;
    }

    @PostMapping
    public RecommendationResponse recommend(
            @RequestHeader(value = VisitorContext.HEADER_NAME, required = false) String visitorHeader,
            @RequestBody RecommendationRequest request
    ) {
        String visitorId = VisitorContext.resolveVisitorId(visitorHeader);
        return evaluateRecommendation(visitorId, request, true);
    }

    @PostMapping("/compare")
    public CompareProductsResponse compare(
            @RequestHeader(value = VisitorContext.HEADER_NAME, required = false) String visitorHeader,
            @Valid @RequestBody CompareProductsRequest request
    ) {
        String visitorId = VisitorContext.resolveVisitorId(visitorHeader);
        VisitorSnapshot snapshot = loadVisitorSnapshot(visitorId);

        CompletableFuture<TargetProduct> futureA = CompletableFuture.supplyAsync(() -> resolveTargetProduct(request.productA()));
        CompletableFuture<TargetProduct> futureB = CompletableFuture.supplyAsync(() -> resolveTargetProduct(request.productB()));
        TargetProduct targetA = futureA.join();
        TargetProduct targetB = futureB.join();

        RecommendationResponse optionA = evaluateRecommendationWithSnapshot(visitorId, snapshot, request.productA(), targetA, false);
        RecommendationResponse optionB = evaluateRecommendationWithSnapshot(visitorId, snapshot, request.productB(), targetB, false);

        int colorScoreA = ColorStylistAdvisor.scoreColorMatch(targetA.color(), snapshot.userProfile());
        int colorScoreB = ColorStylistAdvisor.scoreColorMatch(targetB.color(), snapshot.userProfile());
        int scoreA = scoreForComparison(optionA.recommendation(), colorScoreA);
        int scoreB = scoreForComparison(optionB.recommendation(), colorScoreB);

        String winner;
        String summary;
        if (scoreA > scoreB) {
            winner = "A";
            summary = buildWinnerSummary("A", optionA, optionB, colorScoreA, colorScoreB, snapshot.userProfile().genderMode());
        } else if (scoreB > scoreA) {
            winner = "B";
            summary = buildWinnerSummary("B", optionB, optionA, colorScoreB, colorScoreA, snapshot.userProfile().genderMode());
        } else {
            winner = "TIE";
            summary = "Remis — oba produkty mają bardzo podobny poziom dopasowania i ryzyka.";
        }

        return new CompareProductsResponse(optionA, optionB, winner, summary);
    }

    private String buildWinnerSummary(
            String winnerLabel,
            RecommendationResponse win,
            RecommendationResponse lose,
            int winColorScore,
            int loseColorScore,
            com.olaaw.wardrobefit.model.GenderMode genderMode
    ) {
        String colorTag = win.analyzedProduct().color() != null ? " (" + win.analyzedProduct().color() + ")" : "";
        String reason = winColorScore > loseColorScore
                && win.recommendation().decisionVerdict() == lose.recommendation().decisionVerdict()
                && Math.abs(win.recommendation().confidencePercent() - lose.recommendation().confidencePercent()) <= 3
                ? "lepiej dobrany kolor do Twojego profilu i pewne dopasowanie (" + win.recommendation().confidencePercent() + "%)"
                : "mniejsze ryzyko zwrotu (" + win.recommendation().confidencePercent()
                        + "% vs " + lose.recommendation().confidencePercent() + "%)";
        return "Wygrywa Opcja " + winnerLabel + " (" + win.analyzedProduct().brand() + colorTag + " · "
                + win.recommendation().recommendedSize().displayLabel(genderMode)
                + ") — " + reason + ".";
    }

    private int scoreForComparison(FitRecommendation rec, int colorScore) {
        return rec.decisionVerdict().getSafetyScore() * 1000
                + rec.confidencePercent() * 10
                + colorScore * 35
                - rec.riskNotes().size();
    }

    private VisitorSnapshot loadVisitorSnapshot(String visitorId) {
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

        return new VisitorSnapshot(wardrobe, learnedHistory, userProfile);
    }

    private RecommendationResponse evaluateRecommendation(
            String visitorId,
            RecommendationRequest request,
            boolean saveHistory
    ) {
        VisitorSnapshot snapshot = loadVisitorSnapshot(visitorId);
        TargetProduct target = resolveTargetProduct(request);
        return evaluateRecommendationWithSnapshot(visitorId, snapshot, request, target, saveHistory);
    }

    private RecommendationResponse evaluateRecommendationWithSnapshot(
            String visitorId,
            VisitorSnapshot snapshot,
            RecommendationRequest request,
            TargetProduct target,
            boolean saveHistory
    ) {
        FitPreference preference = request.preference() != null ? request.preference() : FitPreference.REGULAR;

        FitRecommendation recommendation = engine.recommend(
                snapshot.wardrobe(), snapshot.learnedHistory(), snapshot.userProfile(), preference, target
        );

        Long historyId = null;
        if (saveHistory) {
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
            historyId = saved.getId();
        }

        String parserMode = (descriptionParser instanceof SmartProductDescriptionParser smart && smart.isAiEnabled())
                ? "AI_LLM"
                : "RULE_BASED";

        return new RecommendationResponse(historyId, target, recommendation, parserMode);
    }

    private record VisitorSnapshot(
            List<ReferenceGarment> wardrobe,
            List<ReferenceGarment> learnedHistory,
            UserProfile userProfile
    ) {
    }

    public record CompareProductsRequest(
            @NotNull(message = "Produkt A jest wymagany") RecommendationRequest productA,
            @NotNull(message = "Produkt B jest wymagany") RecommendationRequest productB
    ) {
    }

    public record CompareProductsResponse(
            RecommendationResponse optionA,
            RecommendationResponse optionB,
            String winner,
            String summary
    ) {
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
        RecommendationHistoryEntity saved = historyRepository.save(entity);
        globalBrandCalibrationService.refresh();
        return saved;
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
            TargetProduct parsed = descriptionParser.parse(request.rawDescription());
            String brand = (request.brand() != null && !request.brand().isBlank()) ? request.brand() : parsed.brand();
            String name = (request.name() != null && !request.name().isBlank()) ? request.name() : parsed.name();
            GarmentCategory category = request.category() != null ? request.category() : parsed.category();
            GarmentCut cut = request.cut() != null ? request.cut() : parsed.cut();
            FabricStretch stretch = request.stretch() != null ? request.stretch() : parsed.stretch();
            var silhouette = request.silhouette() != null ? request.silhouette() : parsed.silhouette();
            Integer modelHeight = request.modelHeightCm() != null ? request.modelHeightCm() : parsed.modelHeightCm();
            String color = (request.color() != null && !request.color().isBlank()) ? request.color() : parsed.color();
            return new TargetProduct(brand, name, category, cut, stretch, silhouette, modelHeight, color);
        }

        return new TargetProduct(
                (request.brand() != null && !request.brand().isBlank()) ? request.brand() : "Unknown",
                request.name() != null && !request.name().isBlank() ? request.name() : "Produkt ze sklepu",
                request.category() != null ? request.category() : GarmentCategory.TOP,
                request.cut() != null ? request.cut() : GarmentCut.REGULAR,
                request.stretch() != null ? request.stretch() : FabricStretch.LOW,
                request.silhouette(),
                request.modelHeightCm(),
                request.color()
        );
    }
}
