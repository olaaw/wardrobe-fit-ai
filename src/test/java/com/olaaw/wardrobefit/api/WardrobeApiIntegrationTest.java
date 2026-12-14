package com.olaaw.wardrobefit.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
}
