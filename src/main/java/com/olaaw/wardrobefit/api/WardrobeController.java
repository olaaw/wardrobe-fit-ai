package com.olaaw.wardrobefit.api;

import com.olaaw.wardrobefit.ai.RuleBasedProductDescriptionParser;
import com.olaaw.wardrobefit.model.FitArea;
import com.olaaw.wardrobefit.model.FitFeedback;
import com.olaaw.wardrobefit.model.GenderMode;
import com.olaaw.wardrobefit.model.StandardSize;
import com.olaaw.wardrobefit.model.TargetProduct;
import com.olaaw.wardrobefit.persistence.UserProfileEntity;
import com.olaaw.wardrobefit.persistence.UserProfileRepository;
import com.olaaw.wardrobefit.persistence.WardrobeItemEntity;
import com.olaaw.wardrobefit.persistence.WardrobeItemRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/wardrobe")
public class WardrobeController {

    private static final Pattern SIZE_TOKEN_PATTERN =
            Pattern.compile("\\b(XXL|XL|XS|S|M|L|34|36|38|40|42|44|46|48|50|52|54)\\b", Pattern.CASE_INSENSITIVE);

    private final WardrobeItemRepository repository;
    private final UserProfileRepository profileRepository;
    private final RuleBasedProductDescriptionParser descriptionParser;
    private final GlobalBrandCalibrationService globalBrandCalibrationService;

    public WardrobeController(
            WardrobeItemRepository repository,
            UserProfileRepository profileRepository,
            RuleBasedProductDescriptionParser descriptionParser,
            GlobalBrandCalibrationService globalBrandCalibrationService
    ) {
        this.repository = repository;
        this.profileRepository = profileRepository;
        this.descriptionParser = descriptionParser;
        this.globalBrandCalibrationService = globalBrandCalibrationService;
    }

    @GetMapping
    public List<WardrobeItemEntity> listAll(
            @RequestHeader(value = VisitorContext.HEADER_NAME, required = false) String visitorHeader
    ) {
        String visitorId = VisitorContext.resolveVisitorId(visitorHeader);
        return repository.findAllByVisitorIdOrderByCreatedAtDesc(visitorId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WardrobeItemEntity addItem(
            @RequestHeader(value = VisitorContext.HEADER_NAME, required = false) String visitorHeader,
            @Valid @RequestBody AddWardrobeItemRequest request
    ) {
        String visitorId = VisitorContext.resolveVisitorId(visitorHeader);
        WardrobeItemEntity entity = new WardrobeItemEntity(
                visitorId,
                request.brand().trim(),
                request.category(),
                request.size(),
                request.fitFeedback(),
                request.fitArea()
        );
        entity.setReturnedDueToFit(Boolean.TRUE.equals(request.returnedDueToFit()));
        entity.setTrouserFit(request.trouserFit());
        entity.setSilhouette(request.silhouette());
        entity.setStretch(request.stretch() != null
                ? request.stretch()
                : (request.fabricType() != null ? request.fabricType().getStretch() : null));
        entity.setFabricType(request.fabricType());
        entity.setLength(request.length());
        WardrobeItemEntity saved = repository.save(entity);
        globalBrandCalibrationService.refresh();
        return saved;
    }

    @PostMapping("/import")
    @ResponseStatus(HttpStatus.CREATED)
    public List<WardrobeItemEntity> importFromOrderText(
            @RequestHeader(value = VisitorContext.HEADER_NAME, required = false) String visitorHeader,
            @Valid @RequestBody ImportWardrobeRequest request
    ) {
        String visitorId = VisitorContext.resolveVisitorId(visitorHeader);
        GenderMode genderMode = profileRepository.findByVisitorId(visitorId)
                .map(UserProfileEntity::getGenderMode)
                .orElse(GenderMode.WOMEN);
        String[] segments = request.rawText().split("[\\r\\n;]+");
        List<WardrobeItemEntity> saved = new ArrayList<>();
        for (String rawSegment : segments) {
            String segment = rawSegment.trim();
            if (segment.isBlank()) {
                continue;
            }
            TargetProduct parsed = descriptionParser.parse(segment);
            boolean hasKnownBrand = parsed.brand() != null
                    && !parsed.brand().isBlank()
                    && !"Unknown".equalsIgnoreCase(parsed.brand());
            boolean hasExplicitSize = SIZE_TOKEN_PATTERN.matcher(segment).find();
            if (!hasKnownBrand && !hasExplicitSize) {
                continue;
            }
            String brand = hasKnownBrand ? parsed.brand().trim() : extractLeadingBrand(segment);
            if (brand.isBlank()) {
                continue;
            }
            StandardSize size = extractSize(segment, genderMode);
            FitFeedback feedback = extractFeedback(segment);
            boolean returned = isReturnedHint(segment);
            WardrobeItemEntity entity = new WardrobeItemEntity(
                    visitorId,
                    brand,
                    parsed.category(),
                    size,
                    feedback,
                    FitArea.GENERAL
            );
            entity.setReturnedDueToFit(returned);
            saved.add(repository.save(entity));
        }
        if (saved.isEmpty()) {
            throw new IllegalArgumentException("Nie rozpoznano żadnej marki ani rozmiaru. Wpisz np. „Zara marynarka M”.");
        }
        globalBrandCalibrationService.refresh();
        return saved;
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteItem(
            @RequestHeader(value = VisitorContext.HEADER_NAME, required = false) String visitorHeader,
            @PathVariable Long id
    ) {
        String visitorId = VisitorContext.resolveVisitorId(visitorHeader);
        if (!repository.existsByIdAndVisitorId(id, visitorId)) {
            throw new EntityNotFoundException("Wardrobe item not found: " + id);
        }
        repository.deleteById(id);
        globalBrandCalibrationService.refresh();
    }

    @PatchMapping("/{id}")
    public WardrobeItemEntity updateFit(
            @RequestHeader(value = VisitorContext.HEADER_NAME, required = false) String visitorHeader,
            @PathVariable Long id,
            @Valid @RequestBody UpdateWardrobeItemRequest request
    ) {
        String visitorId = VisitorContext.resolveVisitorId(visitorHeader);
        WardrobeItemEntity entity = repository.findById(id)
                .filter(item -> visitorId.equals(item.getVisitorId()))
                .orElseThrow(() -> new EntityNotFoundException("Wardrobe item not found: " + id));
        entity.updateFit(request.fitFeedback(), request.fitArea(), request.returnedDueToFit());
        WardrobeItemEntity saved = repository.save(entity);
        globalBrandCalibrationService.refresh();
        return saved;
    }

    private static StandardSize extractSize(String text, GenderMode genderMode) {
        Matcher matcher = SIZE_TOKEN_PATTERN.matcher(text);
        if (!matcher.find()) {
            return StandardSize.M;
        }
        String token = matcher.group(1).toUpperCase(Locale.ROOT);
        return switch (token) {
            case "XS", "34" -> StandardSize.XS;
            case "S", "36", "46" -> StandardSize.S;
            case "M", "38", "48" -> StandardSize.M;
            case "L", "40", "50" -> StandardSize.L;
            case "XL", "42", "52" -> StandardSize.XL;
            case "XXL", "54" -> StandardSize.XXL;
            case "44" -> genderMode == GenderMode.MEN ? StandardSize.XS : StandardSize.XXL;
            default -> StandardSize.M;
        };
    }

    private static FitFeedback extractFeedback(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("lekko ciasn")) return FitFeedback.SLIGHTLY_TIGHT;
        if (lower.contains("za ciasn") || lower.contains("opina") || lower.contains("za mał")) return FitFeedback.TOO_TIGHT;
        if (lower.contains("lekko luźn") || lower.contains("lekko luzn")) return FitFeedback.SLIGHTLY_LOOSE;
        if (lower.contains("za luźn") || lower.contains("za luzn") || lower.contains("za duż")) return FitFeedback.TOO_LOOSE;
        return FitFeedback.PERFECT;
    }

    private static boolean isReturnedHint(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        return lower.contains("zwrot") || lower.contains("odesł") || lower.contains("odesl");
    }

    private static String extractLeadingBrand(String text) {
        String cleaned = text.replaceFirst("^[-*•\\d.)\\s]+", "").trim();
        String[] parts = cleaned.split("[:\\-–,\\s]+", 2);
        return parts.length > 0 ? parts[0].trim() : "";
    }
}
