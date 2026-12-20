package com.olaaw.wardrobefit.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:privateaccesstest;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "wardrobe.security.access-pin=4829",
        "wardrobe.security.owner-visitor-id=ola-personal"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PrivateAccessFilterTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthEndpointRemainsPublicWhenPinIsEnabled() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void authStatusAndVerifyValidatePin() throws Exception {
        mockMvc.perform(get("/api/auth/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pinRequired").value(true))
                .andExpect(jsonPath("$.authenticated").value(false))
                .andExpect(jsonPath("$.unifiedWardrobe").value(true));

        mockMvc.perform(post("/api/auth/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"pin":"0000"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.authenticated").value(false));

        mockMvc.perform(post("/api/auth/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"pin":"4829"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true));
    }

    @Test
    void blocksApiWithoutValidPinAndUnifiesWardrobeAcrossDevices() throws Exception {
        mockMvc.perform(get("/api/wardrobe"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/wardrobe")
                        .header(PrivateAccessFilter.PIN_HEADER, "9999"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/wardrobe")
                        .header(PrivateAccessFilter.PIN_HEADER, "4829")
                        .header(VisitorContext.HEADER_NAME, "device-phone")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"brand":"Zara","category":"BLAZER","size":"S","fitFeedback":"PERFECT"}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/wardrobe")
                        .header(PrivateAccessFilter.PIN_HEADER, "4829")
                        .header(VisitorContext.HEADER_NAME, "device-laptop"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].brand").value("Zara"));
    }

    @Test
    void rateLimitsRepeatedFailedPinAttempts() throws Exception {
        for (int i = 0; i < 10; i++) {
            mockMvc.perform(post("/api/auth/verify")
                            .with(req -> {
                                req.setRemoteAddr("198.51.100.77");
                                return req;
                            })
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"pin":"0000"}
                                    """))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/auth/verify")
                        .with(req -> {
                            req.setRemoteAddr("198.51.100.77");
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"pin":"4829"}
                                """))
                .andExpect(status().isTooManyRequests());
    }
}
