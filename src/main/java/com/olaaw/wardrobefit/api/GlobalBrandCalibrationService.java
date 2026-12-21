package com.olaaw.wardrobefit.api;

import com.olaaw.wardrobefit.model.FitArea;
import com.olaaw.wardrobefit.model.FitFeedback;
import com.olaaw.wardrobefit.persistence.RecommendationHistoryEntity;
import com.olaaw.wardrobefit.persistence.RecommendationHistoryRepository;
import com.olaaw.wardrobefit.persistence.WardrobeItemEntity;
import com.olaaw.wardrobefit.persistence.WardrobeItemRepository;
import com.olaaw.wardrobefit.service.BrandCalibrationSignal;
import com.olaaw.wardrobefit.service.BrandSizingRegistry;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Aggregates anonymized fit and return outcomes across all visitors and refreshes
 * the in-memory BrandSizingRegistry offsets (Data Flywheel).
 */
@Service
public class GlobalBrandCalibrationService {

    private final WardrobeItemRepository wardrobeRepository;
    private final RecommendationHistoryRepository historyRepository;
    private final BrandSizingRegistry brandSizingRegistry;

    public GlobalBrandCalibrationService(
            WardrobeItemRepository wardrobeRepository,
            RecommendationHistoryRepository historyRepository,
            BrandSizingRegistry brandSizingRegistry
    ) {
        this.wardrobeRepository = wardrobeRepository;
        this.historyRepository = historyRepository;
        this.brandSizingRegistry = brandSizingRegistry;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void refreshOnStartup() {
        refresh();
    }

    public void refresh() {
        List<BrandCalibrationSignal> signals = new ArrayList<>();

        for (WardrobeItemEntity item : wardrobeRepository.findAll()) {
            if (item.getBrand() == null || item.getBrand().isBlank()) continue;
            if (item.getFitArea() == FitArea.LENGTH) continue;
            String outcome = mapFeedbackToOutcome(item.getFitFeedback());
            if (outcome != null) {
                signals.add(new BrandCalibrationSignal(item.getBrand(), outcome, item.isReturnedDueToFit()));
            }
        }

        for (RecommendationHistoryEntity entry : historyRepository.findAll()) {
            if (entry.getTargetBrand() == null || entry.getActualOutcome() == null) continue;
            String normalizedOutcome = entry.getActualOutcome().trim().toUpperCase(Locale.ROOT);
            if ("PASUJE".equals(normalizedOutcome)
                    || "ZA_CIASNE".equals(normalizedOutcome)
                    || "ZA_LUZNE".equals(normalizedOutcome)) {
                boolean returned = !"PASUJE".equals(normalizedOutcome);
                signals.add(new BrandCalibrationSignal(entry.getTargetBrand(), normalizedOutcome, returned));
            }
        }

        brandSizingRegistry.applyGlobalCalibration(signals);
    }

    private static String mapFeedbackToOutcome(FitFeedback feedback) {
        if (feedback == null) return null;
        return switch (feedback) {
            case PERFECT -> "PASUJE";
            case TOO_TIGHT, SLIGHTLY_TIGHT -> "ZA_CIASNE";
            case TOO_LOOSE, SLIGHTLY_LOOSE -> "ZA_LUZNE";
        };
    }
}
