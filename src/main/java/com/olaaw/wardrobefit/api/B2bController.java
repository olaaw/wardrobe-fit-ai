package com.olaaw.wardrobefit.api;

import com.olaaw.wardrobefit.model.FitArea;
import com.olaaw.wardrobefit.model.FitFeedback;
import com.olaaw.wardrobefit.persistence.RecommendationHistoryEntity;
import com.olaaw.wardrobefit.persistence.RecommendationHistoryRepository;
import com.olaaw.wardrobefit.persistence.WardrobeItemEntity;
import com.olaaw.wardrobefit.persistence.WardrobeItemRepository;
import com.olaaw.wardrobefit.service.BrandSizingRegistry;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Exposes anonymized Data Flywheel analytics and dynamic brand calibration for B2B e-commerce stores.
 */
@RestController
@RequestMapping("/api/b2b")
public class B2bController {

    private final WardrobeItemRepository wardrobeRepository;
    private final RecommendationHistoryRepository historyRepository;
    private final BrandSizingRegistry brandSizingRegistry;

    public B2bController(
            WardrobeItemRepository wardrobeRepository,
            RecommendationHistoryRepository historyRepository,
            BrandSizingRegistry brandSizingRegistry
    ) {
        this.wardrobeRepository = wardrobeRepository;
        this.historyRepository = historyRepository;
        this.brandSizingRegistry = brandSizingRegistry;
    }

    @GetMapping("/insights")
    public B2bInsightsResponse getInsights() {
        List<WardrobeItemEntity> allItems = wardrobeRepository.findAll();
        List<RecommendationHistoryEntity> allHistory = historyRepository.findAll();

        Map<String, BrandAccumulator> statsByBrand = new HashMap<>();
        for (WardrobeItemEntity item : allItems) {
            String brand = normalizeDisplayBrand(item.getBrand());
            if (brand.isBlank()) continue;
            BrandAccumulator acc = statsByBrand.computeIfAbsent(brand, k -> new BrandAccumulator(brand));
            acc.recordWardrobeItem(item);
        }
        for (RecommendationHistoryEntity entry : allHistory) {
            String brand = normalizeDisplayBrand(entry.getTargetBrand());
            if (brand.isBlank() || "Unknown".equalsIgnoreCase(brand)) continue;
            BrandAccumulator acc = statsByBrand.computeIfAbsent(brand, k -> new BrandAccumulator(brand));
            acc.recordHistoryOutcome(entry.getActualOutcome());
        }

        List<BrandInsight> insights = statsByBrand.values().stream()
                .map(acc -> acc.toInsight(brandSizingRegistry.getBaseBrandOffset(acc.brand)))
                .sorted(Comparator.comparingInt(BrandInsight::returnsCount).reversed()
                        .thenComparingInt(BrandInsight::signalsCount).reversed())
                .limit(10)
                .toList();

        long totalReturns = allItems.stream().filter(WardrobeItemEntity::isReturnedDueToFit).count();
        return new B2bInsightsResponse(
                allItems.size(),
                allHistory.size(),
                totalReturns,
                insights
        );
    }

    private static String normalizeDisplayBrand(String raw) {
        return raw == null ? "" : raw.trim();
    }

    public record B2bInsightsResponse(
            long totalWardrobeItems,
            long totalRecommendations,
            long totalReturnsReported,
            List<BrandInsight> brandInsights
    ) {
    }

    public record BrandInsight(
            String brand,
            int signalsCount,
            int returnsCount,
            double baseOffset,
            double calibratedOffset,
            String topIssueArea
    ) {
    }

    private static final class BrandAccumulator {
        private final String brand;
        private int signalsCount = 0;
        private int returnsCount = 0;
        private double adjustmentSum = 0.0;
        private final Map<FitArea, Integer> areaCounts = new HashMap<>();

        private BrandAccumulator(String brand) {
            this.brand = brand;
        }

        private void recordWardrobeItem(WardrobeItemEntity item) {
            signalsCount++;
            if (item.isReturnedDueToFit()) {
                returnsCount++;
            }
            double weight = item.isReturnedDueToFit() ? 0.12 : 0.06;
            if (item.getFitFeedback() == FitFeedback.TOO_TIGHT || item.getFitFeedback() == FitFeedback.SLIGHTLY_TIGHT) {
                adjustmentSum += weight;
            } else if (item.getFitFeedback() == FitFeedback.TOO_LOOSE || item.getFitFeedback() == FitFeedback.SLIGHTLY_LOOSE) {
                adjustmentSum -= weight;
            }
            if (item.getFitArea() != null && item.getFitArea() != FitArea.GENERAL) {
                areaCounts.merge(item.getFitArea(), 1, Integer::sum);
            }
        }

        private void recordHistoryOutcome(String outcome) {
            if (outcome == null) return;
            String upper = outcome.toUpperCase(Locale.ROOT);
            if ("PASUJE".equals(upper)) {
                signalsCount++;
            } else if ("ZA_CIASNE".equals(upper)) {
                signalsCount++;
                adjustmentSum += 0.08;
            } else if ("ZA_LUZNE".equals(upper)) {
                signalsCount++;
                adjustmentSum -= 0.08;
            }
        }

        private BrandInsight toInsight(double baseOffset) {
            double clampedDelta = Math.max(-0.35, Math.min(0.35, adjustmentSum));
            double calibrated = Math.round((baseOffset + clampedDelta) * 100.0) / 100.0;
            String topArea = areaCounts.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(e -> e.getKey().getPolishLabel())
                    .orElse("brak zgłoszeń");
            return new BrandInsight(brand, signalsCount, returnsCount, baseOffset, calibrated, topArea);
        }
    }
}
