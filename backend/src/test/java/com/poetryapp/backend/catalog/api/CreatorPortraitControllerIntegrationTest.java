package com.poetryapp.backend.catalog.api;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.UUID;

import com.poetryapp.backend.catalog.domain.Creator;
import com.poetryapp.backend.catalog.repository.CreatorRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CreatorPortraitControllerIntegrationTest {

    @TempDir
    static Path mediaDirectory;

    @DynamicPropertySource
    static void mediaPath(DynamicPropertyRegistry registry) {
        registry.add("app.media.storage-dir", () -> mediaDirectory.toString());
    }

    @Autowired
    private CreatorRepository creators;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void exposesPortraitUrlAndServesImage() throws Exception {
        byte[] image = Base64.getDecoder().decode("UklGRiIAAABXRUJQVlA4IBYAAAAwAQCdASoBAAEADsD+JaQAA3AAAAAA");
        Path directory = Files.createDirectories(mediaDirectory.resolve("portraits"));
        Files.write(directory.resolve("test-portrait.webp"), image);
        UUID id = create("test-portrait.webp");
        String url = "/api/v1/creators/" + id + "/portrait";

        mockMvc.perform(get("/api/v1/creators"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.id == '" + id + "')].portraitUrl", hasItem(url)));
        mockMvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/webp"))
                .andExpect(content().bytes(image));
    }

    @Test
    void missingAndInvalidPortraitsReturnNotFound() throws Exception {
        for (UUID id : new UUID[] {UUID.randomUUID(), create(null),
                create("absent.webp"), create("../outside.webp"), create("invalid.png")}) {
            mockMvc.perform(get("/api/v1/creators/{id}/portrait", id))
                    .andExpect(status().isNotFound());
        }
    }

    private UUID create(String key) {
        Creator creator = new Creator("Test portrait " + UUID.randomUUID(), null);
        creator.setPortraitKey(key);
        return creators.saveAndFlush(creator).getId();
    }
}
