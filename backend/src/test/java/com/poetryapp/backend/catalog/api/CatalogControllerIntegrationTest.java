package com.poetryapp.backend.catalog.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.poetryapp.backend.catalog.domain.Creator;
import com.poetryapp.backend.catalog.domain.CreatorRole;
import com.poetryapp.backend.catalog.domain.LiteraryWork;
import com.poetryapp.backend.catalog.domain.MediaItem;
import com.poetryapp.backend.catalog.domain.MediaSourceType;
import com.poetryapp.backend.catalog.domain.MediaType;
import com.poetryapp.backend.catalog.domain.PublicationStatus;
import com.poetryapp.backend.catalog.domain.TranscriptStatus;
import com.poetryapp.backend.catalog.repository.CreatorRepository;
import com.poetryapp.backend.catalog.repository.LiteraryWorkRepository;
import com.poetryapp.backend.catalog.repository.MediaItemRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CatalogControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired private MediaItemRepository media;
    @Autowired private CreatorRepository creators;
    @Autowired private LiteraryWorkRepository works;

    @Test
    void shouldReturnAnEmptyPageWhenThereAreNoPublishedMediaItems() throws Exception {
        mockMvc.perform(get("/api/v1/media"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void shouldNotExposeUnpublishedMediaByIdentifier() throws Exception {
        mockMvc.perform(get("/api/v1/media/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource not found"));
    }

    @Test
    void shouldRejectPageSizesAboveTheConfiguredMaximum() throws Exception {
        mockMvc.perform(get("/api/v1/media").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid request"));
    }

    @Test
    void shouldReturnAnEmptyCreatorPageWhenTheCatalogIsEmpty() throws Exception {
        mockMvc.perform(get("/api/v1/creators").param("role", "POET"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    void resolvesPublicSlugAndOldUuidAndReturnsLinksForEachConfirmedRelation() throws Exception {
        Creator author = creators.save(new Creator("Poeta testowy", null));
        Creator first = creators.save(new Creator("Pierwsza osoba", null));
        Creator second = creators.save(new Creator("Druga osoba", null));
        MediaItem recording = recording("sluchowisko");
        recording.addCredit(author, CreatorRole.POET);
        recording.addCredit(first, CreatorRole.ARTIST);
        recording.addCredit(second, CreatorRole.ARTIST);
        recording.publish();
        media.saveAndFlush(recording);

        for (String slug : new String[] {"utwor-a", "utwor-b", "utwor-roboczy"}) {
            LiteraryWork work = new LiteraryWork(slug, slug, null, author);
            work.addRecording(recording);
            if (!slug.equals("utwor-roboczy")) {
                work.publish();
            }
            works.saveAndFlush(work);
        }

        mockMvc.perform(get("/api/v1/media/by-slug/{slug}", recording.getSlug()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(recording.getId().toString()));
        mockMvc.perform(get("/api/v1/media/{id}", recording.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value(recording.getSlug()));
        mockMvc.perform(get("/api/v1/media/{id}/relations", recording.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authors.length()").value(1))
                .andExpect(jsonPath("$.authors[0].id").value(author.getId().toString()))
                .andExpect(jsonPath("$.performers.length()").value(2))
                .andExpect(jsonPath("$.performers[0].id").value(second.getId().toString()))
                .andExpect(jsonPath("$.performers[1].id").value(first.getId().toString()))
                .andExpect(jsonPath("$.works.length()").value(2))
                .andExpect(jsonPath("$.works[0].slug").value("utwor-a"))
                .andExpect(jsonPath("$.works[1].slug").value("utwor-b"));
    }

    @Test
    void hidesArchivedAndUnpublishedRecordingsFromBothAddressesAndRelations() throws Exception {
        MediaItem archived = recording("wycofane");
        archived.publish();
        archived.archive();
        media.saveAndFlush(archived);
        MediaItem draft = media.saveAndFlush(recording("robocze"));

        for (MediaItem item : new MediaItem[] {archived, draft}) {
            mockMvc.perform(get("/api/v1/media/{id}", item.getId())).andExpect(status().isNotFound());
            mockMvc.perform(get("/api/v1/media/{id}/relations", item.getId())).andExpect(status().isNotFound());
            mockMvc.perform(get("/api/v1/media/by-slug/{slug}", item.getSlug())).andExpect(status().isNotFound());
        }
    }

    private static MediaItem recording(String slug) {
        return new MediaItem(slug, slug, MediaType.AUDIO, MediaSourceType.LOCAL_FILE, null,
                null, UUID.randomUUID() + ".mp3", "audio/mpeg", null, null, 12345L,
                PublicationStatus.PROCESSING, TranscriptStatus.NOT_AVAILABLE);
    }

}
