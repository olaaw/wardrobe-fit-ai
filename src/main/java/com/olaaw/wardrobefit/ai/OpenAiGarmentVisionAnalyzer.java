package com.olaaw.wardrobefit.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.olaaw.wardrobefit.model.FabricStretch;
import com.olaaw.wardrobefit.model.GarmentCategory;
import com.olaaw.wardrobefit.model.GarmentCut;
import com.olaaw.wardrobefit.model.GarmentSilhouette;
import com.olaaw.wardrobefit.model.StandardSize;
import com.olaaw.wardrobefit.model.TargetProduct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * Multimodal OpenAI-compatible vision analyzer for clothing tags and store product screenshots.
 * Falls back to rule-based hint parsing when OPENAI_API_KEY is not configured or on API errors.
 */
@Service
public class OpenAiGarmentVisionAnalyzer implements GarmentVisionAnalyzer {

    private static final Logger log = LoggerFactory.getLogger(OpenAiGarmentVisionAnalyzer.class);

    private static final String SYSTEM_PROMPT = """
            Analyze the clothing photo (garment tag, care label, or online store screenshot).
            Return ONLY valid JSON with keys:
            brand (string, e.g. "Zara", or "Unknown" if not visible),
            name (short Polish product name, e.g. "Koszula lniana" or "Sukienka midi"),
            category (one of DRESS, TOP, BLOUSE, SHIRT, BLAZER, TROUSERS, SKIRT, COAT),
            size (one of XS, S, M, L, XL, XXL if a size like XS..XXL or EU 34..44 is visible on a tag, otherwise null),
            cut (one of SLIM, REGULAR, OVERSIZE),
            silhouette (one of FITTED_PENCIL, FLARED_A_LINE, WRAP, STRAIGHT, OVERSIZE),
            stretch (one of NONE, LOW, HIGH — infer from fabric composition if visible, e.g. elastane = HIGH/LOW, 100% cotton/linen = NONE),
            color (short Polish color name visible on garment, e.g. "beżowy", "granatowy", "czarny", "oliwkowy", "ecru", or empty string if unclear),
            materialNote (short Polish summary of visible fabric/tag info, or empty string).
            """;

    private final RuleBasedProductDescriptionParser fallbackParser;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String apiKey;
    private final String model;
    private final String baseUrl;

    @Autowired
    public OpenAiGarmentVisionAnalyzer(
            RuleBasedProductDescriptionParser fallbackParser,
            ObjectMapper objectMapper,
            @Value("${wardrobe.ai.openai.api-key:}") String apiKey,
            @Value("${wardrobe.ai.openai.model:gpt-4o-mini}") String model,
            @Value("${wardrobe.ai.openai.base-url:https://api.openai.com/v1}") String baseUrl
    ) {
        this(
                fallbackParser,
                objectMapper,
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build(),
                apiKey,
                model,
                baseUrl
        );
    }

    OpenAiGarmentVisionAnalyzer(
            RuleBasedProductDescriptionParser fallbackParser,
            ObjectMapper objectMapper,
            HttpClient httpClient,
            String apiKey,
            String model,
            String baseUrl
    ) {
        this.fallbackParser = fallbackParser;
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model;
        this.baseUrl = baseUrl;
    }

    @Override
    public boolean isAiEnabled() {
        return !apiKey.isBlank();
    }

    @Override
    public GarmentVisionResult analyze(byte[] imageBytes, String contentType, String hint) {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new IllegalArgumentException("Image bytes must not be empty");
        }
        String safeContentType = (contentType == null || contentType.isBlank()) ? "image/jpeg" : contentType.trim();

        if (!isAiEnabled()) {
            return fallbackResult(hint, "Tryb offline (brak OPENAI_API_KEY) — uzupełniono na podstawie podpowiedzi.");
        }

        try {
            return analyzeWithOpenAi(imageBytes, safeContentType, hint);
        } catch (Exception ex) {
            log.warn("Vision AI analysis failed, falling back to hint parser: {}", ex.getMessage());
            return fallbackResult(hint, "Błąd połączenia z AI Vision — użyto trybu awaryjnego.");
        }
    }

    private GarmentVisionResult analyzeWithOpenAi(byte[] imageBytes, String contentType, String hint) throws Exception {
        String base64 = Base64.getEncoder().encodeToString(imageBytes);
        String dataUrl = "data:" + contentType + ";base64," + base64;
        String userText = (hint != null && !hint.isBlank())
                ? "Additional user context: " + hint.trim()
                : "Extract garment attributes from this image.";

        Map<String, Object> payload = Map.of(
                "model", model,
                "temperature", 0.0,
                "response_format", Map.of("type", "json_object"),
                "messages", List.of(
                        Map.of("role", "system", "content", SYSTEM_PROMPT),
                        Map.of("role", "user", "content", List.of(
                                Map.of("type", "text", "text", userText),
                                Map.of("type", "image_url", "image_url", Map.of("url", dataUrl))
                        ))
                )
        );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/chat/completions"))
                .timeout(Duration.ofSeconds(25))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("OpenAI Vision API returned HTTP " + response.statusCode());
        }

        JsonNode root = objectMapper.readTree(response.body());
        JsonNode choices = root.path("choices");
        if (!choices.isArray() || choices.isEmpty()) {
            throw new IllegalStateException("OpenAI Vision API returned empty choices");
        }

        String content = choices.get(0).path("message").path("content").asText("");
        if (content.isBlank()) {
            throw new IllegalStateException("OpenAI Vision API returned blank content");
        }

        JsonNode parsed = objectMapper.readTree(content);
        GarmentCut detectedCut = parseEnumOrDefault(GarmentCut.class, parsed.path("cut"), GarmentCut.REGULAR);
        GarmentSilhouette defaultSilhouette = switch (detectedCut) {
            case SLIM -> GarmentSilhouette.FITTED_PENCIL;
            case REGULAR -> GarmentSilhouette.STRAIGHT;
            case OVERSIZE -> GarmentSilhouette.OVERSIZE;
        };
        return new GarmentVisionResult(
                readTextOrDefault(parsed, "brand", "Unknown"),
                readTextOrDefault(parsed, "name", "Ubranie ze zdjęcia"),
                parseEnumOrDefault(GarmentCategory.class, parsed.path("category"), GarmentCategory.TOP),
                parseSizeOrNull(parsed.path("size")),
                detectedCut,
                parseEnumOrDefault(FabricStretch.class, parsed.path("stretch"), FabricStretch.LOW),
                parseEnumOrDefault(GarmentSilhouette.class, parsed.path("silhouette"), defaultSilhouette),
                readTextOrDefault(parsed, "color", ""),
                readTextOrDefault(parsed, "materialNote", ""),
                "AI_VISION"
        );
    }

    private GarmentVisionResult fallbackResult(String hint, String note) {
        if (hint == null || hint.isBlank()) {
            return new GarmentVisionResult(
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    note,
                    "OFFLINE_FALLBACK"
            );
        }
        String safeHint = hint.trim();
        TargetProduct parsed = fallbackParser.parse(safeHint);
        StandardSize inferredSize = inferSizeFromText(safeHint);
        return new GarmentVisionResult(
                parsed.brand(),
                parsed.name(),
                parsed.category(),
                inferredSize,
                parsed.cut(),
                parsed.stretch(),
                parsed.silhouette(),
                "",
                note,
                "OFFLINE_FALLBACK"
        );
    }

    private static StandardSize parseSizeOrNull(JsonNode node) {
        if (node.isMissingNode() || node.isNull()) {
            return null;
        }
        return parseSizeToken(node.asText(""));
    }

    private static StandardSize inferSizeFromText(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        for (String token : text.split("[\\s,;:/()]+")) {
            StandardSize size = parseSizeToken(token);
            if (size != null) {
                return size;
            }
        }
        return null;
    }

    private static StandardSize parseSizeToken(String rawToken) {
        if (rawToken == null) {
            return null;
        }
        String normalized = rawToken.trim().toUpperCase();
        return switch (normalized) {
            case "XS", "34" -> StandardSize.XS;
            case "S", "36" -> StandardSize.S;
            case "M", "38" -> StandardSize.M;
            case "L", "40" -> StandardSize.L;
            case "XL", "42" -> StandardSize.XL;
            case "XXL", "44" -> StandardSize.XXL;
            default -> null;
        };
    }

    private static String readTextOrDefault(JsonNode node, String field, String fallback) {
        JsonNode child = node.path(field);
        if (child.isMissingNode() || child.isNull()) {
            return fallback;
        }
        String value = child.asText("").trim();
        return value.isEmpty() ? fallback : value;
    }

    private static <E extends Enum<E>> E parseEnumOrDefault(Class<E> enumType, JsonNode node, E fallback) {
        if (node.isMissingNode() || node.isNull()) {
            return fallback;
        }
        String raw = node.asText("").trim().toUpperCase();
        if (raw.isEmpty()) {
            return fallback;
        }
        try {
            return Enum.valueOf(enumType, raw);
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }
}
