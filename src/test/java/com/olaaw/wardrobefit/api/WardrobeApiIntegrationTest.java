package com.olaaw.wardrobefit.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:wardrobetest;DB_CLOSE_DELAY=-1",
        "wardrobe.ai.openai.api-key="
})
@AutoConfigureMockMvc
class WardrobeApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void addsWardrobeItemAndGeneratesRecommendation() throws Exception {
        mockMvc.perform(post("/api/wardrobe")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "brand": "Mohito",
                                  "category": "DRESS",
                                  "size": "M",
                                  "fitFeedback": "PERFECT"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.brand").value("Mohito"));

        mockMvc.perform(post("/api/recommendations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "rawDescription": "Mohito sukienka dzianinowa, 95% wiskoza, 5% elastan",
                                  "preference": "REGULAR"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recommendation.recommendedSize").value("M"))
                .andExpect(jsonPath("$.parserMode").value("RULE_BASED"));

        mockMvc.perform(get("/api/recommendations/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].targetBrand").value("Mohito"));
    }

    @Test
    void rejectsInvalidWardrobeRequest() throws Exception {
        mockMvc.perform(post("/api/wardrobe")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "brand": "",
                                  "category": "DRESS",
                                  "size": "M",
                                  "fitFeedback": "PERFECT"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void listsKnownBrandsSortedAndFormatted() throws Exception {
        mockMvc.perform(get("/api/brands"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(22))
                .andExpect(jsonPath("$[0]").value("Adidas"))
                .andExpect(jsonPath("$[?(@ == 'H&M')]").isNotEmpty())
                .andExpect(jsonPath("$[?(@ == 'Levi\\'s')]").isNotEmpty())
                .andExpect(jsonPath("$[?(@ == 'Massimo Dutti')]").isNotEmpty())
                .andExpect(jsonPath("$[?(@ == 'Pull&Bear')]").isNotEmpty());
    }

    @Test
    void updatesWardrobeItemFitFeedback() throws Exception {
        String createdJson = mockMvc.perform(post("/api/wardrobe")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "brand": "Zara",
                                  "category": "BLAZER",
                                  "size": "L",
                                  "fitFeedback": "TOO_TIGHT",
                                  "fitArea": "SHOULDERS"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String id = createdJson.replaceAll(".*\"id\":(\\d+).*", "$1");

        mockMvc.perform(patch("/api/wardrobe/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fitFeedback": "PERFECT"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fitFeedback").value("PERFECT"))
                .andExpect(jsonPath("$.fitArea").value("GENERAL"));
    }

    @Test
    void listsBrandOffsetsAndImportsOrderTextWithReturnFlag() throws Exception {
        mockMvc.perform(get("/api/brands/offsets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.Zara").value(0.25))
                .andExpect(jsonPath("$['H&M']").value(-0.20));

        mockMvc.perform(post("/api/wardrobe/import")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "rawText": "Zara marynarka M\\nMohito sukienka S (zwrot, za ciasne)"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].brand").value("Zara"))
                .andExpect(jsonPath("$[0].size").value("M"))
                .andExpect(jsonPath("$[0].returnedDueToFit").value(false))
                .andExpect(jsonPath("$[1].brand").value("Mohito"))
                .andExpect(jsonPath("$[1].size").value("S"))
                .andExpect(jsonPath("$[1].fitFeedback").value("TOO_TIGHT"))
                .andExpect(jsonPath("$[1].returnedDueToFit").value(true));

        mockMvc.perform(get("/api/b2b/insights"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalWardrobeItems").isNumber())
                .andExpect(jsonPath("$.brandInsights").isArray());

        mockMvc.perform(post("/api/wardrobe/import")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "rawText": "jakieś losowe zdanie bez marki i rozmiaru"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void persistsTrouserFitForTrousersAndIgnoresForOtherCategories() throws Exception {
        mockMvc.perform(post("/api/wardrobe")
                        .header(VisitorContext.HEADER_NAME, "trouser-fit-test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "brand": "Mohito",
                                  "category": "TROUSERS",
                                  "size": "M",
                                  "fitFeedback": "PERFECT",
                                  "trouserFit": "WIDE_LEG"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.trouserFit").value("WIDE_LEG"));

        mockMvc.perform(post("/api/wardrobe")
                        .header(VisitorContext.HEADER_NAME, "trouser-fit-test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "brand": "Mohito",
                                  "category": "TOP",
                                  "size": "M",
                                  "fitFeedback": "PERFECT",
                                  "trouserFit": "WIDE_LEG"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.trouserFit").doesNotExist());
    }

    @Test
    void comparesTwoProductsAndPicksSaferOption() throws Exception {
        mockMvc.perform(post("/api/wardrobe")
                        .header(VisitorContext.HEADER_NAME, "compare-test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "brand": "Mohito",
                                  "category": "DRESS",
                                  "size": "M",
                                  "fitFeedback": "PERFECT"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/recommendations/compare")
                        .header(VisitorContext.HEADER_NAME, "compare-test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productA": {
                                    "rawDescription": "LocalBrand sukienka slim fit, 100% len",
                                    "preference": "REGULAR"
                                  },
                                  "productB": {
                                    "rawDescription": "Mohito sukienka regular, 95% wiskoza, 5% elastan",
                                    "preference": "REGULAR"
                                  }
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.winner").value("B"))
                .andExpect(jsonPath("$.optionA.recommendation.decisionVerdict").value("SKIP_HIGH_RISK"))
                .andExpect(jsonPath("$.optionB.recommendation.recommendedSize").value("M"));
    }

    @Test
    void persistsSilhouetteStretchAndLengthOnWardrobeItem() throws Exception {
        mockMvc.perform(post("/api/wardrobe")
                        .header(VisitorContext.HEADER_NAME, "details-test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "brand": "Mohito",
                                  "category": "DRESS",
                                  "size": "M",
                                  "fitFeedback": "PERFECT",
                                  "silhouette": "FLARED_A_LINE",
                                  "stretch": "HIGH",
                                  "length": "LONG"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.silhouette").value("FLARED_A_LINE"))
                .andExpect(jsonPath("$.stretch").value("HIGH"))
                .andExpect(jsonPath("$.length").value("LONG"));

        mockMvc.perform(post("/api/wardrobe")
                        .header(VisitorContext.HEADER_NAME, "details-test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "brand": "Zara",
                                  "category": "TOP",
                                  "size": "S",
                                  "fitFeedback": "PERFECT",
                                  "fabricType": "LINEN"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fabricType").value("LINEN"))
                .andExpect(jsonPath("$.stretch").value("NONE"));
    }

    @Test
    void importsEuSize44AccordingToProfileGenderMode() throws Exception {
        // Default WOMEN mode: EU 44 -> XXL
        mockMvc.perform(post("/api/wardrobe/import")
                        .header(VisitorContext.HEADER_NAME, "import-women-44")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "rawText": "Zara sukienka 44"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].size").value("XXL"));

        // MEN mode: EU 44 -> XS
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/profile")
                        .header(VisitorContext.HEADER_NAME, "import-men-44")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "genderMode": "MEN"
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/wardrobe/import")
                        .header(VisitorContext.HEADER_NAME, "import-men-44")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "rawText": "Vistula marynarka 44"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].brand").value("Vistula"))
                .andExpect(jsonPath("$[0].size").value("XS"));
    }
}
