package com.olaaw.wardrobefit.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.olaaw.wardrobefit.model.FabricStretch;
import com.olaaw.wardrobefit.model.GarmentCategory;
import com.olaaw.wardrobefit.model.GarmentCut;
import com.olaaw.wardrobefit.model.TargetProduct;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SmartProductDescriptionParserTest {

    private final RuleBasedProductDescriptionParser fallbackParser = new RuleBasedProductDescriptionParser();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void usesFallbackWithoutHttpCallWhenApiKeyIsBlank() {
        HttpClient httpClient = mock(HttpClient.class);
        SmartProductDescriptionParser parser = new SmartProductDescriptionParser(
                fallbackParser,
                objectMapper,
                httpClient,
                "   ",
                "gpt-4o-mini",
                "https://api.openai.com/v1"
        );

        assertFalse(parser.isAiEnabled());
        TargetProduct product = parser.parse("Mohito sukienka ołówkowa dopasowana, 2% elastan");

        assertEquals("Mohito", product.brand());
        assertEquals(GarmentCategory.DRESS, product.category());
        verifyNoInteractions(httpClient);
    }

    @Test
    @SuppressWarnings("unchecked")
    void parsesValidOpenAiJsonResponse() throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("""
                {
                  "choices": [
                    {
                      "message": {
                        "content": "{\\"brand\\":\\"Reserved\\",\\"name\\":\\"Marynarka wełniana\\",\\"category\\":\\"BLAZER\\",\\"cut\\":\\"OVERSIZE\\",\\"stretch\\":\\"NONE\\"}"
                      }
                    }
                  ]
                }
                """);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(response);

        SmartProductDescriptionParser parser = new SmartProductDescriptionParser(
                fallbackParser,
                objectMapper,
                httpClient,
                "test-key",
                "gpt-4o-mini",
                "https://api.openai.com/v1"
        );

        assertTrue(parser.isAiEnabled());
        TargetProduct product = parser.parse("Reserved marynarka wełniana oversize");

        assertEquals("Reserved", product.brand());
        assertEquals("Marynarka wełniana", product.name());
        assertEquals(GarmentCategory.BLAZER, product.category());
        assertEquals(GarmentCut.OVERSIZE, product.cut());
        assertEquals(FabricStretch.NONE, product.stretch());
    }

    @Test
    @SuppressWarnings("unchecked")
    void handlesLowercaseUnknownEnumsAndNullFieldsGracefully() throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("""
                {
                  "choices": [
                    {
                      "message": {
                        "content": "{\\"brand\\":null,\\"name\\":\\"   \\",\\"category\\":\\"skirt\\",\\"cut\\":\\"WEIRD_CUT\\",\\"stretch\\":null}"
                      }
                    }
                  ]
                }
                """);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(response);

        SmartProductDescriptionParser parser = new SmartProductDescriptionParser(
                fallbackParser,
                objectMapper,
                httpClient,
                "test-key",
                "gpt-4o-mini",
                "https://api.openai.com/v1"
        );

        TargetProduct product = parser.parse("Spódnica plisowana");

        assertEquals("Unknown", product.brand());
        assertEquals("Product", product.name());
        assertEquals(GarmentCategory.SKIRT, product.category());
        assertEquals(GarmentCut.REGULAR, product.cut());
        assertEquals(FabricStretch.LOW, product.stretch());
    }

    @Test
    @SuppressWarnings("unchecked")
    void fallsBackToRuleBasedParserOnHttpErrorOrEmptyChoices() throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(503);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(response);

        SmartProductDescriptionParser parser = new SmartProductDescriptionParser(
                fallbackParser,
                objectMapper,
                httpClient,
                "test-key",
                "gpt-4o-mini",
                "https://api.openai.com/v1"
        );

        TargetProduct onHttp503 = parser.parse("Zara koszula oversize, 100% bawełna, bez elastanu");
        assertEquals("Zara", onHttp503.brand());
        assertEquals(GarmentCategory.SHIRT, onHttp503.category());
        assertEquals(GarmentCut.OVERSIZE, onHttp503.cut());

        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenThrow(new IOException("timeout"));

        TargetProduct onIoError = parser.parse("Mohito sukienka ołówkowa dopasowana, 2% elastan");
        assertEquals("Mohito", onIoError.brand());
        assertEquals(GarmentCategory.DRESS, onIoError.category());
    }

    @Test
    @SuppressWarnings("unchecked")
    void extractsSilhouetteModelHeightAndColorFromLlmJson() throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("""
                {
                  "choices": [
                    {
                      "message": {
                        "content": "{\\"brand\\":\\"Mango\\",\\"name\\":\\"Sukienka kopertowa\\",\\"category\\":\\"DRESS\\",\\"cut\\":\\"SLIM\\",\\"silhouette\\":\\"WRAP\\",\\"stretch\\":\\"LOW\\",\\"modelHeightCm\\":178,\\"color\\":\\"oliwkowy\\"}"
                      }
                    }
                  ]
                }
                """);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(response);

        SmartProductDescriptionParser parser = new SmartProductDescriptionParser(
                fallbackParser,
                objectMapper,
                httpClient,
                "test-key",
                "gpt-4o-mini",
                "https://api.openai.com/v1"
        );

        TargetProduct product = parser.parse("Mango sukienka kopertowa oliwkowa, modelka ma 178 cm");

        assertEquals(com.olaaw.wardrobefit.model.GarmentSilhouette.WRAP, product.silhouette());
        assertEquals(178, product.modelHeightCm());
        assertEquals("oliwkowy", product.color());
    }
}
