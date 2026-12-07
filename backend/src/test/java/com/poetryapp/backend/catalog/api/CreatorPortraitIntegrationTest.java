package com.poetryapp.backend.catalog.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.UUID;

import com.poetryapp.backend.catalog.domain.Creator;
import com.poetryapp.backend.catalog.repository.CreatorRepository;
import com.poetryapp.backend.catalog.service.CreatorPortraitImportCommand;
import com.poetryapp.backend.catalog.service.CreatorPortraitImportService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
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
class CreatorPortraitIntegrationTest {

    // Synthetic 4×5 WebP, generated as a solid color for the test.
    private static final byte[] WEBP =
            Base64.getDecoder().decode("UklGRh4AAABXRUJQVlA4TBEAAAAvAwABAAfQrlo1qf+BiOh/AAA=");
    private static final String KEY = "a".repeat(64) + ".webp";

    @TempDir
    static Path mediaDirectory;

    @TempDir
    Path prepared;

    @DynamicPropertySource
    static void mediaPath(DynamicPropertyRegistry registry) {
        registry.add("app.media.storage-dir", () -> mediaDirectory.toString());
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private CreatorRepository creators;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private CreatorPortraitImportService importer;

    @Test
    void listsPublicPortraitUrlAndServesWebp() throws Exception {
        Path portraits = Files.createDirectories(mediaDirectory.resolve("portraits"));
        Files.write(portraits.resolve(KEY), WEBP);
        Creator creator = saveCreator(KEY);
        String portraitUrl = "/api/v1/creators/" + creator.getId() + "/portrait";

        mvc.perform(get("/api/v1/creators"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(creator.getId().toString()))
                .andExpect(jsonPath("$.content[0].displayName").value(creator.getDisplayName()))
                .andExpect(jsonPath("$.content[0].biography").value("Biogram testowy"))
                .andExpect(jsonPath("$.content[0].portraitUrl").value(portraitUrl))
                .andExpect(jsonPath("$.content[0].portraitStorageKey").doesNotExist());

        mvc.perform(get(portraitUrl))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/webp"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(WEBP));
    }

    @Test
    void leavesLegacyCreatorResponseCompatibleAndReturns404ForUnknownOrUnassignedPortrait() throws Exception {
        Creator creator = saveCreator(null);

        mvc.perform(get("/api/v1/creators"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(creator.getId().toString()))
                .andExpect(jsonPath("$.content[0].portraitUrl").doesNotHaveJsonPath());

        expectMissingPortrait(creator.getId());
        expectMissingPortrait(UUID.randomUUID());
    }

    @Test
    void returns404ForMissingOrInvalidFileTraversalAndSymbolicLink() throws Exception {
        Path portraits = Files.createDirectories(mediaDirectory.resolve("portraits"));
        Path outside = Files.write(mediaDirectory.resolve("other.webp"), WEBP);
        String linkKey = "b".repeat(64) + ".webp";
        Files.createSymbolicLink(portraits.resolve(linkKey), outside);
        String invalidFileKey = "d".repeat(64) + ".webp";
        Files.writeString(portraits.resolve(invalidFileKey), "not an image");

        expectMissingPortrait(saveCreator("c".repeat(64) + ".webp").getId());
        expectMissingPortrait(saveCreator(invalidFileKey).getId());
        expectMissingPortrait(saveCreator("../other.webp").getId());
        expectMissingPortrait(saveCreator(linkKey).getId());
    }

    @Test
    void importsVerifiedPortraitIdempotentlyAndSkipsMissingOrMismatchedData() throws Exception {
        Path source = Files.createDirectory(prepared.resolve("artist-portraits")).resolve("artist.webp");
        Files.write(source, WEBP);
        Creator creator = saveCreator(null);
        UUID id = creator.getId();
        String name = creator.getDisplayName();
        String relativePath = "artist-portraits/artist.webp";

        importer.importPortrait(id, name, prepared, relativePath, true);
        assertNull(creator.getPortraitStorageKey());
        assertThrows(IllegalArgumentException.class,
                () -> importer.importPortrait(UUID.randomUUID(), name, prepared, relativePath, true));
        assertThrows(IllegalArgumentException.class,
                () -> importer.importPortrait(id, "Inne nazwisko", prepared, relativePath, true));
        assertThrows(IOException.class,
                () -> importer.importPortrait(id, name, prepared, "artist-portraits/missing.webp", true));

        importer.importPortrait(id, name, prepared, relativePath, false);
        entityManager.flush();
        entityManager.clear();
        String key = creators.findById(id).orElseThrow().getPortraitStorageKey();
        Path imported = mediaDirectory.resolve("portraits").resolve(key);
        var attributes = Files.getLastModifiedTime(imported);

        importer.importPortrait(id, name, prepared, relativePath, false);
        assertEquals(attributes, Files.getLastModifiedTime(imported));
        mvc.perform(get("/api/v1/creators/{id}/portrait", id))
                .andExpect(status().isOk())
                .andExpect(content().bytes(WEBP));
    }

    @Test
    void skipsBothAssignmentsForDuplicateUuid() throws Exception {
        Path sources = Files.createDirectory(prepared.resolve("portraits"));
        Files.write(sources.resolve("first.webp"), WEBP);
        Files.write(sources.resolve("second.webp"), WEBP);
        Creator creator = saveCreator(null);
        String prefix = creator.getId() + "\t" + creator.getDisplayName() + "\tportraits/";
        Path manifest = Files.writeString(prepared.resolve("portrait-import.tsv"),
                prefix + "first.webp\n" + prefix + "second.webp\n");

        var command = new CreatorPortraitImportCommand(importer, manifest, false);
        assertThrows(IllegalStateException.class, () -> command.run(new DefaultApplicationArguments()));
        assertNull(creator.getPortraitStorageKey());
    }

    private Creator saveCreator(String key) {
        Creator creator = new Creator("Twórca testowy", "Biogram testowy");
        creator.assignPortrait(key);
        return creators.saveAndFlush(creator);
    }

    private void expectMissingPortrait(UUID id) throws Exception {
        mvc.perform(get("/api/v1/creators/{id}/portrait", id).accept("image/webp"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Portrait not found"));
    }
}
