package com.olaaw.wardrobefit.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.olaaw.wardrobefit.model.FabricStretch;
import com.olaaw.wardrobefit.model.GarmentCategory;
import com.olaaw.wardrobefit.model.GarmentCut;
import com.olaaw.wardrobefit.model.TargetProduct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Parses raw store product descriptions using an OpenAI-compatible LLM when configured,
 * falling back seamlessly to RuleBasedProductDescriptionParser offline or on API errors.
 */
@Service
@Primary
public class SmartProductDescriptionParser implements ProductDescriptionParser {

    private static final Logger log = LoggerFactory.getLogger(SmartProductDescriptionParser.class);

    private static final String SYSTEM_PROMPT = """
            Extract clothing attributes from the product description and return ONLY valid JSON with keys:
            brand (string), name (short string), category (one of DRESS, TOP, BLAZER, TROUSERS, SKIRT, COAT),
            cut (one of SLIM, REGULAR, OVERSIZE), stretch (one of NONE, LOW, HIGH).
            """;

    private final RuleBasedProductDescriptionParser fallbackParser;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String apiKey;
    private final String model;
    private final String baseUrl;

    public SmartProductDescriptionParser(
            RuleBasedProductDescriptionParser fallbackParser,
            ObjectMapper objectMapper,
            @Value("${wardrobe.ai.openai.api-key:}") String apiKey,
            @Value("${wardrobe.ai.openai.model:gpt-4o-mini}") String model,
            @Value("${wardrobe.ai.openai.base-url:https://api.openai.com/v1}") String baseUrl
    ) {
        this.fallbackParser = fallbackParser;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model;
        this.baseUrl = baseUrl;
    }

    public boolean isAiEnabled() {
        return !apiKey.isBlank();
    }

    @Override
    public TargetProduct parse(String rawDescription) {
        if (!isAiEnabled()) {
            return fallbackParser.parse(rawDescription);
        }

        try {
            return parseWithOpenAi(rawDescription);
        } catch (Exception ex) {
            log.warn("LLM parsing failed, falling back to rule-based parser: {}", ex.getMessage());
            return fallbackParser.parse(rawDescription);
        }
    }

    private TargetProduct parseWithOpenAi(String rawDescription) throws Exception {
        Map<String, Object> payload = Map.of(
                "model", model,
                "temperature", 0.0,
                "response_format", Map.of("type", "json_object"),
                "messages", List.of(
                        Map.of("role", "system", "content", SYSTEM_PROMPT),
                        Map.of("role", "user", "content", rawDescription)
                )
        );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/chat/completions"))
                .timeout(Duration.ofSeconds(15))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("OpenAI API returned HTTP " + response.statusCode());
        }

        JsonNode root = objectMapper.readTree(response.body());
        String content = root.path("choices").get(0).path("message").path("content").asText();
        JsonNode parsed = objectMapper.readTree(content);

        return new TargetProduct(
                parsed.path("brand").asText("Unknown"),
                parsed.path("name").asText("Product"),
                GarmentCategory.valueOf(parsed.path("category").asText("TOP")),
                GarmentCut.valueOf(parsed.path("cut").asText("REGULAR")),
                FabricStretch.valueOf(parsed.path("stretch").asText("LOW"))
        );
    }
}
