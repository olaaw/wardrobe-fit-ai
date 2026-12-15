package com.olaaw.wardrobefit.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:isolationtest;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VisitorIsolationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void isolatesWardrobeAndProfilePerVisitorHeader() throws Exception {
        mockMvc.perform(post("/api/wardrobe")
                        .header(VisitorContext.HEADER_NAME, "tester-ania")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"brand":"Zara","category":"DRESS","size":"S","fitFeedback":"PERFECT"}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/profile")
                        .header(VisitorContext.HEADER_NAME, "tester-ania")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"heightCm":165,"bodyType":"HOURGLASS"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.heightCm").value(165));

        mockMvc.perform(get("/api/wardrobe")
                        .header(VisitorContext.HEADER_NAME, "tester-kasia"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/profile")
                        .header(VisitorContext.HEADER_NAME, "tester-kasia"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.heightCm").doesNotExist());

        mockMvc.perform(get("/api/wardrobe")
                        .header(VisitorContext.HEADER_NAME, "tester-ania"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(delete("/api/session")
                        .header(VisitorContext.HEADER_NAME, "tester-ania"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/wardrobe")
                        .header(VisitorContext.HEADER_NAME, "tester-ania"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void rateLimiterBlocksExcessiveVisionRequests() {
        VisionRateLimiter limiter = new VisionRateLimiter(2);
        limiter.checkAllowed("visitor-1");
        limiter.checkAllowed("visitor-1");

        assertThrows(RateLimitExceededException.class, () -> limiter.checkAllowed("visitor-1"));
        limiter.checkAllowed("visitor-2");
    }
}
