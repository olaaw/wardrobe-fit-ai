package com.olaaw.wardrobefit.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:visiontest;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VisionControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void analyzesUploadedImageInOfflineFallbackMode() throws Exception {
        MockMultipartFile image = new MockMultipartFile(
                "image",
                "tag.jpg",
                "image/jpeg",
                new byte[]{1, 2, 3, 4}
        );

        mockMvc.perform(multipart("/api/vision/analyze")
                        .file(image)
                        .param("hint", "Reserved sukienka S 2% elastan"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.brand").value("Reserved"))
                .andExpect(jsonPath("$.category").value("DRESS"))
                .andExpect(jsonPath("$.size").value("S"))
                .andExpect(jsonPath("$.analysisMode").value("OFFLINE_FALLBACK"));
    }

    @Test
    void rejectsEmptyImageFile() throws Exception {
        MockMultipartFile emptyImage = new MockMultipartFile(
                "image",
                "empty.jpg",
                "image/jpeg",
                new byte[0]
        );

        mockMvc.perform(multipart("/api/vision/analyze").file(emptyImage))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsNonImageContentType() throws Exception {
        MockMultipartFile textFile = new MockMultipartFile(
                "image",
                "notes.txt",
                "text/plain",
                "hello".getBytes()
        );

        mockMvc.perform(multipart("/api/vision/analyze").file(textFile))
                .andExpect(status().isBadRequest());
    }
}
