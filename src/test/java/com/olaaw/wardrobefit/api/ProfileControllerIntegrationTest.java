package com.olaaw.wardrobefit.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:profiletest;DB_CLOSE_DELAY=-1",
        "wardrobe.ai.openai.api-key="
})
@AutoConfigureMockMvc
class ProfileControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void returnsDefaultProfileThenPersistsValidUpdates() throws Exception {
        mockMvc.perform(get("/api/profile"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bodyType").value("UNKNOWN"))
                .andExpect(jsonPath("$.bestClothingChoices").isArray());

        mockMvc.perform(put("/api/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "heightCm": 168,
                                  "bodyType": "PEAR",
                                  "braBandEu": 75,
                                  "braCup": "D"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.heightCm").value(168))
                .andExpect(jsonPath("$.bodyType").value("PEAR"))
                .andExpect(jsonPath("$.braBandEu").value(75))
                .andExpect(jsonPath("$.braCup").value("D"))
                .andExpect(jsonPath("$.bestClothingChoices", notNullValue()));

        mockMvc.perform(get("/api/profile"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.heightCm").value(168))
                .andExpect(jsonPath("$.bodyType").value("PEAR"))
                .andExpect(jsonPath("$.braBandEu").value(75))
                .andExpect(jsonPath("$.braCup").value("D"));
    }

    @Test
    void rejectsIncompleteOrInvalidBraSize() throws Exception {
        mockMvc.perform(put("/api/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "heightCm": 168,
                                  "bodyType": "PEAR",
                                  "braBandEu": 75
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "heightCm": 168,
                                  "bodyType": "PEAR",
                                  "braBandEu": 73,
                                  "braCup": "D"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void persistsMenGenderModeAndClearsBraSize() throws Exception {
        mockMvc.perform(put("/api/profile")
                        .header(VisitorContext.HEADER_NAME, "men-mode-test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "heightCm": 188,
                                  "bodyType": "RECTANGLE",
                                  "braBandEu": 75,
                                  "braCup": "D",
                                  "genderMode": "MEN"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.genderMode").value("MEN"))
                .andExpect(jsonPath("$.braBandEu").doesNotExist())
                .andExpect(jsonPath("$.braCup").doesNotExist());

        mockMvc.perform(get("/api/profile")
                        .header(VisitorContext.HEADER_NAME, "men-mode-test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.genderMode").value("MEN"));
    }

    @Test
    void rejectsOutOfRangeHeightViaBeanValidation() throws Exception {
        mockMvc.perform(put("/api/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "heightCm": 110,
                                  "bodyType": "PEAR"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("heightCm:")));

        mockMvc.perform(put("/api/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "heightCm": 250,
                                  "bodyType": "PEAR"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("heightCm:")));
    }

    @Test
    void exposesOpenApiDocs() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").exists());
    }
}
