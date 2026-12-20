package com.olaaw.wardrobefit.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.olaaw.wardrobefit.model.FabricStretch;
import com.olaaw.wardrobefit.model.GarmentCategory;
import com.olaaw.wardrobefit.model.GarmentCut;
import com.olaaw.wardrobefit.model.StandardSize;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OpenAiGarmentVisionAnalyzerTest {

    private final RuleBasedProductDescriptionParser fallbackParser = new RuleBasedProductDescriptionParser();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void usesOfflineFallbackWithoutHttpCallWhenApiKeyIsBlank() {
        HttpClient httpClient = mock(HttpClient.class);
        OpenAiGarmentVisionAnalyzer analyzer = new OpenAiGarmentVisionAnalyzer(
                fallbackParser,
                objectMapper,
                httpClient,
                "",
                "gpt-4o-mini",
                "https://api.openai.com/v1"
        );

        assertFalse(analyzer.isAiEnabled());
        GarmentVisionResult result = analyzer.analyze(
                new byte[]{1, 2, 3},
                "image/jpeg",
                "Zara sukienka rozmiar M 2% elastan"
        );

        assertEquals("Zara", result.brand());
        assertEquals(GarmentCategory.DRESS, result.category());
        assertEquals(StandardSize.M, result.size());
        assertEquals("OFFLINE_FALLBACK", result.analysisMode());
        verifyNoInteractions(httpClient);
    }

    @Test
    @SuppressWarnings("unchecked")
    void parsesValidOpenAiVisionResponseIncludingEuSize() throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("""
                {
                  "choices": [
                    {
                      "message": {
                        "content": "{\\"brand\\":\\"COS\\",\\"name\\":\\"Koszula bawełniana\\",\\"category\\":\\"TOP\\",\\"size\\":\\"38\\",\\"cut\\":\\"OVERSIZE\\",\\"stretch\\":\\"NONE\\",\\"materialNote\\":\\"100% bawełna organiczna\\"}"
                      }
                    }
                  ]
                }
                """);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(response);

        OpenAiGarmentVisionAnalyzer analyzer = new OpenAiGarmentVisionAnalyzer(
                fallbackParser,
                objectMapper,
                httpClient,
                "test-key",
                "gpt-4o-mini",
                "https://api.openai.com/v1"
        );

        assertTrue(analyzer.isAiEnabled());
        GarmentVisionResult result = analyzer.analyze(new byte[]{10, 20, 30}, "image/png", null);

        assertEquals("COS", result.brand());
        assertEquals("Koszula bawełniana", result.name());
        assertEquals(GarmentCategory.TOP, result.category());
        assertEquals(StandardSize.M, result.size());
        assertEquals(GarmentCut.OVERSIZE, result.cut());
        assertEquals(FabricStretch.NONE, result.stretch());
        assertEquals("100% bawełna organiczna", result.materialNote());
        assertEquals("AI_VISION", result.analysisMode());
    }

    @Test
    @SuppressWarnings("unchecked")
    void fallsBackGracefullyOnHttpError() throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenThrow(new IOException("Network timeout"));

        OpenAiGarmentVisionAnalyzer analyzer = new OpenAiGarmentVisionAnalyzer(
                fallbackParser,
                objectMapper,
                httpClient,
                "test-key",
                "gpt-4o-mini",
                "https://api.openai.com/v1"
        );

        GarmentVisionResult result = analyzer.analyze(
                new byte[]{5, 6},
                "image/jpeg",
                "Mango marynarka 40"
        );

        assertEquals("Mango", result.brand());
        assertEquals(GarmentCategory.BLAZER, result.category());
        assertEquals(StandardSize.L, result.size());
        assertEquals("OFFLINE_FALLBACK", result.analysisMode());
    }

    @Test
    void rejectsEmptyImageBytes() {
        OpenAiGarmentVisionAnalyzer analyzer = new OpenAiGarmentVisionAnalyzer(
                fallbackParser,
                objectMapper,
                mock(HttpClient.class),
                "",
                "gpt-4o-mini",
                "https://api.openai.com/v1"
        );

        assertThrows(IllegalArgumentException.class, () -> analyzer.analyze(new byte[0], "image/jpeg", null));
    }

    @Test
    void parsesXxlAndEu44InFallbackHint() {
        OpenAiGarmentVisionAnalyzer analyzer = new OpenAiGarmentVisionAnalyzer(
                fallbackParser,
                objectMapper,
                mock(HttpClient.class),
                "",
                "gpt-4o-mini",
                "https://api.openai.com/v1"
        );

        GarmentVisionResult byLabel = analyzer.analyze(new byte[]{1}, "image/jpeg", "Zara płaszcz XXL");
        assertEquals(StandardSize.XXL, byLabel.size());

        GarmentVisionResult byEu = analyzer.analyze(new byte[]{1}, "image/jpeg", "Reserved sukienka 44");
        assertEquals(StandardSize.XXL, byEu.size());
    }
}
