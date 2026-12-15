package com.olaaw.wardrobefit.api;

import com.olaaw.wardrobefit.ai.GarmentVisionAnalyzer;
import com.olaaw.wardrobefit.ai.GarmentVisionResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Locale;

@RestController
@RequestMapping("/api/vision")
@Tag(name = "AI Vision", description = "Analiza zdjęć metek oraz zrzutów ekranu produktów ze sklepów")
public class VisionController {

    private final GarmentVisionAnalyzer visionAnalyzer;
    private final VisionRateLimiter rateLimiter;

    public VisionController(GarmentVisionAnalyzer visionAnalyzer, VisionRateLimiter rateLimiter) {
        this.visionAnalyzer = visionAnalyzer;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping(value = "/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Rozpoznaj markę, rozmiar, kategorię i materiał ze zdjęcia")
    public GarmentVisionResult analyzeImage(
            @RequestHeader(value = VisitorContext.HEADER_NAME, required = false) String visitorHeader,
            @RequestPart("image") MultipartFile image,
            @RequestParam(value = "hint", required = false) String hint,
            HttpServletRequest request
    ) throws IOException {
        if (image == null || image.isEmpty()) {
            throw new IllegalArgumentException("Wybierz zdjęcie metki lub produktu (plik nie może być pusty).");
        }

        String contentType = image.getContentType();
        if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new IllegalArgumentException("Obsługiwane są wyłącznie pliki graficzne (JPG, PNG, WEBP).");
        }

        String rateKey = VisitorContext.resolveVisitorId(visitorHeader) + ":" + request.getRemoteAddr();
        rateLimiter.checkAllowed(rateKey);

        return visionAnalyzer.analyze(image.getBytes(), contentType, hint);
    }
}
