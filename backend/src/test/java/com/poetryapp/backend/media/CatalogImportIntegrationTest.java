package com.poetryapp.backend.media;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

import com.poetryapp.backend.catalog.domain.Creator;
import com.poetryapp.backend.catalog.domain.MediaItem;
import com.poetryapp.backend.catalog.domain.PublicationStatus;
import com.poetryapp.backend.catalog.domain.Transcript;
import com.poetryapp.backend.catalog.domain.TranscriptStatus;
import com.poetryapp.backend.catalog.repository.CreatorRepository;
import com.poetryapp.backend.catalog.repository.LiteraryWorkRepository;
import com.poetryapp.backend.catalog.repository.MediaItemRepository;
import com.poetryapp.backend.catalog.repository.TranscriptRepository;
import com.poetryapp.backend.catalog.service.CreatorPortraitImportService;
import com.poetryapp.backend.media.CatalogImportManifest.Person;
import com.poetryapp.backend.media.CatalogImportManifest.Recording;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:catalogImport;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
@AutoConfigureMockMvc
class CatalogImportIntegrationTest {

    private static final Person AUTHOR = new Person("Poeta Żółć", null);
    private static final Person ARTIST = new Person("Anna Łącka", null);
    private static final Person SECOND_ARTIST = new Person("Jan Źdźbło", null);
    private static final byte[] WEBP =
            Base64.getDecoder().decode("UklGRh4AAABXRUJQVlA4TBEAAAAvAwABAAfQrlo1qf+BiOh/AAA=");

    @TempDir
    static Path root;

    @TempDir
    Path prepared;

    @DynamicPropertySource
    static void storage(DynamicPropertyRegistry registry) {
        registry.add("app.media.storage-dir", () -> root.resolve("media").toString());
        registry.add("app.media.incoming-dir", () -> root.resolve("incoming").toString());
        registry.add("app.media.max-file-size-bytes", () -> "1024");
    }

    @Autowired MediaImportService importer;
    @Autowired CatalogRecordingImportService catalog;
    @Autowired CatalogArchiveService archive;
    @Autowired CatalogCreatorResolver resolver;
    @Autowired CreatorRepository creators;
    @Autowired MediaItemRepository media;
    @Autowired LiteraryWorkRepository works;
    @Autowired TranscriptRepository transcripts;
    @Autowired JdbcTemplate jdbc;
    @Autowired TransactionTemplate transaction;
    @Autowired MockMvc mvc;
    @Autowired CreatorPortraitImportService springPortraits;

    @BeforeEach
    void reset() throws IOException {
        for (String table : List.of("work_recording", "literary_work", "media_credit", "media_item", "creator")) {
            jdbc.update("DELETE FROM " + table);
        }
        Path store = Files.createDirectories(root.resolve("media"));
        try (var files = Files.walk(store)) {
            for (Path path : files.sorted(java.util.Comparator.reverseOrder()).filter(p -> !p.equals(store)).toList()) {
                Files.delete(path);
            }
        }
        Files.createDirectories(root.resolve("incoming"));
        Files.createDirectory(prepared.resolve("video"));
        Files.createDirectory(prepared.resolve("audio"));
    }

    @Test
    void previewsThenPublishesOneRecordingWithWorkAndAllConfirmedCreators() throws Exception {
        Creator savedPoet = creators.saveAndFlush(new Creator(AUTHOR.name(), "Biogram"));
        Files.write(prepared.resolve("video/Łąka.mp4"), video(1));
        Recording entry = entry("laka", "Łąka", "video/Łąka.mp4", ARTIST, SECOND_ARTIST);
        var source = importer.inspectPrepared(prepared, entry.source());

        assertTrue(catalog.process(entry, source, true).contains(savedPoet.getId().toString()));
        assertEquals(1, creators.count());
        assertEquals(0, works.count());
        assertEquals(0, media.count());
        assertEquals(0, storedFiles());

        catalog.process(entry, source, false);
        var recording = media.findBySha256(source.sha256()).orElseThrow();
        assertEquals("laka", recording.getSlug());
        assertEquals(12345L, recording.getDurationMs());
        var workId = works.findBySlug("laka").orElseThrow().getId();
        assertEquals(savedPoet.getId(), jdbc.queryForObject("SELECT author_id FROM literary_work", UUID.class));
        assertEquals(2, count("SELECT count(*) FROM media_credit WHERE credit_role = 'ARTIST'"));
        assertEquals(1, count("SELECT count(*) FROM media_credit WHERE credit_role = 'POET'"));
        assertEquals(3, creators.count());
        assertEquals(1, storedFiles());
        assertArrayEquals(video(1), Files.readAllBytes(root.resolve("media").resolve(recording.getStorageKey())));

        catalog.process(entry, source, false);
        assertEquals(recording.getId(), media.findAll().getFirst().getId());
        assertEquals(workId, works.findAll().getFirst().getId());
        assertEquals(3, count("SELECT count(*) FROM media_credit"));
        assertEquals(1, count("SELECT count(*) FROM work_recording"));
        assertEquals(1, storedFiles());
        mvc.perform(get("/api/v1/media/{id}/stream", recording.getId()).header("Range", "bytes=4-7"))
                .andExpect(status().isPartialContent())
                .andExpect(header().string("Content-Range", "bytes 4-7/24"))
                .andExpect(content().string("ftyp"));
    }

    @Test
    void reusesHashFromLegacyImportAndEnrichesOriginalUuid() throws Exception {
        byte[] mp3 = {(byte) 0xff, (byte) 0xfb, (byte) 0x90, 0x64, 0, 0};
        Files.write(root.resolve("incoming/Track 02.mp3"), mp3);
        MediaItem legacy = importer.importMp3("Track 02.mp3", "Track 02");
        saveTracks(legacy);
        Files.write(prepared.resolve("audio/Łąka.mp3"), mp3);
        Recording entry = entry("laka", "Łąka", "audio/Łąka.mp3", ARTIST);

        catalog.process(entry, importer.inspectPrepared(prepared, entry.source()), false);

        var enriched = media.findAll().getFirst();
        assertEquals(legacy.getId(), enriched.getId());
        assertEquals("track-02", enriched.getSlug());
        assertEquals(legacy.getPublishedAt().truncatedTo(java.time.temporal.ChronoUnit.MILLIS),
                enriched.getPublishedAt().truncatedTo(java.time.temporal.ChronoUnit.MILLIS));
        assertEquals(legacy.getStorageKey(), enriched.getStorageKey());
        assertEquals(12345L, enriched.getDurationMs());
        assertEquals(2, count("SELECT count(*) FROM media_credit"));
        assertEquals(1, count("SELECT count(*) FROM work_recording"));
        assertEquals(1, storedFiles());
        mvc.perform(get("/api/v1/media/{id}/transcripts", legacy.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].translatorName").value("Tłumacz"))
                .andExpect(jsonPath("$[0].status").value("VERIFIED"))
                .andExpect(jsonPath("$[1].fullText").value("Wers PL"));
        mvc.perform(get("/api/v1/media/{id}/stream", legacy.getId()).header("Range", "bytes=0-3"))
                .andExpect(status().isPartialContent())
                .andExpect(header().string("Content-Type", "audio/mpeg"));
    }

    @Test
    void rejectsAmbiguousCreatorAndMetadataThatCouldMisidentifyARecording() throws Exception {
        Creator first = creators.save(new Creator(ARTIST.name(), null));
        creators.save(new Creator(ARTIST.name(), null));
        Files.write(prepared.resolve("video/one.mp4"), video(1));
        Recording ambiguous = entry("laka", "Łąka", "video/one.mp4", ARTIST);
        var source = importer.inspectPrepared(prepared, ambiguous.source());
        assertTrue(assertThrows(IllegalArgumentException.class, () -> catalog.process(ambiguous, source, false))
                .getMessage().contains(first.getId().toString()));
        assertEquals(0, media.count());
        assertEquals(0, storedFiles());

        Recording resolved = entry("laka", "Łąka", "video/one.mp4", new Person(ARTIST.name(), first.getId()));
        catalog.process(resolved, source, false);
        Recording falseCredit = entry("laka", "Łąka", "video/one.mp4", SECOND_ARTIST);
        assertThrows(IllegalArgumentException.class, () -> catalog.process(falseCredit, source, false));

        Files.write(prepared.resolve("video/two.mp4"), video(2));
        Recording possibleAlternate = entry("laka", "Łąka", "video/two.mp4", SECOND_ARTIST);
        assertThrows(IllegalArgumentException.class, () ->
                catalog.process(possibleAlternate, importer.inspectPrepared(prepared, possibleAlternate.source()), false));
        assertEquals(1, media.count());
    }

    @Test
    void rejectsMissingInvalidOversizedAndEscapingSources() throws Exception {
        Path actual = Files.write(prepared.resolve("video/actual.mp4"), video(1));
        Files.createSymbolicLink(prepared.resolve("video/link.mp4"), actual);
        Files.write(prepared.resolve("video/invalid.mp4"), new byte[24]);
        Files.write(prepared.resolve("video/oversize.mp4"), new byte[1025]);
        for (String path : List.of("video/missing.mp4", "video/link.mp4")) {
            assertThrows(IOException.class, () -> importer.inspectPrepared(prepared, path));
        }
        for (String path : List.of("../actual.mp4", "/video/actual.mp4", "video/../video/actual.mp4",
                "video\\actual.mp4", "video/invalid.mp4", "video/oversize.mp4", "audio/actual.mp4")) {
            assertThrows(IllegalArgumentException.class, () -> importer.inspectPrepared(prepared, path));
        }
        Path outside = Files.createDirectory(prepared.resolve("alternate"));
        Files.write(outside.resolve("actual.mp3"), new byte[4]);
        Files.delete(prepared.resolve("audio"));
        Files.createSymbolicLink(prepared.resolve("audio"), outside);
        assertThrows(IOException.class, () -> importer.inspectPrepared(prepared, "audio/actual.mp3"));
        assertEquals(0, storedFiles());
    }

    @Test
    void rolledBackPublicationLeavesNoPublicRecordsAndRetryReusesVerifiedBytes() throws Exception {
        Files.write(prepared.resolve("video/one.mp4"), video(1));
        Recording entry = entry("laka", "Łąka", "video/one.mp4", ARTIST);
        var source = importer.inspectPrepared(prepared, entry.source());

        transaction.executeWithoutResult(status -> {
            try {
                catalog.process(entry, source, false);
                status.setRollbackOnly();
            } catch (IOException exception) {
                throw new AssertionError(exception);
            }
        });

        assertEquals(0, creators.count());
        assertEquals(0, media.count());
        assertEquals(0, works.count());
        assertEquals(1, storedFiles());
        mvc.perform(get("/api/v1/media")).andExpect(jsonPath("$.content").isEmpty());
        mvc.perform(get("/api/v1/works/laka")).andExpect(status().isNotFound());

        catalog.process(entry, source, false);
        assertEquals(1, storedFiles());
        assertEquals(1, media.count());
        assertEquals(2, count("SELECT count(*) FROM media_credit"));
    }

    @Test
    void archivesOnlyApprovedRecordingsAndPreservesOtherInterpretationsAndTracks() throws Exception {
        Files.write(prepared.resolve("video/one.mp4"), video(1));
        Files.write(prepared.resolve("video/two.mp4"), video(2));
        Recording old = entry("laka", "Łąka", "video/one.mp4", ARTIST);
        catalog.process(old, importer.inspectPrepared(prepared, old.source()), false);
        var oldRecording = media.findAll().getFirst();
        saveTracks(oldRecording);
        Recording replacement = new Recording("other-slug", "Łąka", "video/two.mp4", 10000L, true,
                AUTHOR, List.of(SECOND_ARTIST), null, true, List.of());
        var newSource = importer.inspectPrepared(prepared, replacement.source());
        catalog.process(replacement, newSource, false);
        var retained = media.findBySha256(newSource.sha256()).orElseThrow();
        assertEquals("laka-jan-zdzblo", retained.getSlug());
        var artist = creators.findAll().stream().filter(c -> c.getDisplayName().equals(ARTIST.name())).findFirst().orElseThrow();
        List<Person> targets = List.of(new Person(ARTIST.name(), artist.getId()));
        var plan = archive.preview(targets);

        assertEquals(1, plan.candidates().size());
        assertEquals(oldRecording.getId(), plan.candidates().getFirst().id());
        assertThrows(IllegalArgumentException.class, () -> archive.archive(targets, "bad approval"));
        mvc.perform(get("/api/v1/media/{id}", oldRecording.getId()))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"));
        assertEquals(1, archive.archive(targets, plan.approval()).archived());
        assertEquals(0, archive.archive(targets, plan.approval()).archived());

        var archived = media.findById(oldRecording.getId()).orElseThrow();
        assertEquals(PublicationStatus.ARCHIVED, archived.getPublicationStatus());
        assertEquals(oldRecording.getPublishedAt(), archived.getPublishedAt());
        assertEquals(2, storedFiles());
        assertEquals(2, count("SELECT count(*) FROM work_recording"));
        assertEquals(4, count("SELECT count(*) FROM media_credit"));
        assertEquals(1, count("SELECT count(*) FROM transcript WHERE translator_name = 'Tłumacz' "
                + "AND verification_status = 'VERIFIED' AND public_visible = TRUE"));
        assertEquals(1, count("SELECT count(*) FROM transcript_segment WHERE start_ms = 100"));
        for (String suffix : List.of("", "/stream", "/transcript", "/transcripts")) {
            mvc.perform(get("/api/v1/media/{id}" + suffix, oldRecording.getId()))
                    .andExpect(status().isNotFound());
        }
        mvc.perform(get("/api/v1/media"))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(retained.getId().toString()));
        mvc.perform(get("/api/v1/works/laka"))
                .andExpect(jsonPath("$.recordings.length()").value(1))
                .andExpect(jsonPath("$.recordings[0].id").value(retained.getId().toString()));
        mvc.perform(get("/api/v1/creators/{id}/media?role=ARTIST", artist.getId()))
                .andExpect(jsonPath("$.content").isEmpty());
        mvc.perform(get("/api/v1/creators?role=ARTIST"))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].displayName").value(SECOND_ARTIST.name()));
        mvc.perform(get("/api/v1/creators"))
                .andExpect(jsonPath("$.content.length()").value(2));
        mvc.perform(get("/api/v1/creators?role=POET"))
                .andExpect(jsonPath("$.content[0].displayName").value(AUTHOR.name()));
    }

    @Test
    void preventsArchiveWhenAnotherArtistSharesTheRecording() throws Exception {
        Files.write(prepared.resolve("video/one.mp4"), video(1));
        Recording entry = entry("laka", "Łąka", "video/one.mp4", ARTIST, SECOND_ARTIST);
        catalog.process(entry, importer.inspectPrepared(prepared, entry.source()), false);
        var artist = creators.findAll().stream().filter(c -> c.getDisplayName().equals(ARTIST.name())).findFirst().orElseThrow();
        List<Person> targets = List.of(new Person(ARTIST.name(), artist.getId()));
        var plan = archive.preview(targets);

        assertTrue(plan.candidates().getFirst().shared());
        assertThrows(IllegalArgumentException.class, () -> archive.archive(targets, plan.approval()));
        assertEquals(PublicationStatus.PUBLISHED, media.findAll().getFirst().getPublicationStatus());
    }

    @Test
    void commandReportsDuplicateContentAndStillImportsIndependentRowsAndPortraits() throws Exception {
        Files.write(prepared.resolve("video/łaka.mp4"), video(1));
        Files.write(prepared.resolve("video/kopia.mp4"), video(1));
        Files.write(prepared.resolve("video/piesn.mp4"), video(2));
        Files.createDirectory(prepared.resolve("metadata"));
        Files.createDirectory(prepared.resolve("artist-portraits"));
        Files.write(prepared.resolve("artist-portraits/anna.webp"), WEBP);
        Files.writeString(prepared.resolve("metadata/catalog.json"), """
                {
                  "version": 1,
                  "recordings": [
                    {"slug":"laka","title":"Łąka","source":"video/łaka.mp4","confirmed":true},
                    {"slug":"kopia","title":"Kopia","source":"video/kopia.mp4","confirmed":true},
                    {"slug":"piesn","title":"Pieśń","source":"video/piesn.mp4","durationMs":123,
                      "confirmed":true,"author":{"name":"Poeta Żółć"},"artists":[{"name":"Anna Łącka"}]},
                    {"slug":"odlozone","title":"Odłożone","source":"audio/niegotowe.mp3","confirmed":false}
                  ],
                  "portraits": [{"creator":{"name":"Anna Łącka"},"source":"artist-portraits/anna.webp"}]
                }
                """);
        var preview = new CatalogImportCommand(importer, catalog, resolver, springPortraits, archive,
                prepared, "metadata/catalog.json", "preview", "");
        assertThrows(IllegalStateException.class, () -> preview.run(null));
        assertEquals(0, media.count());
        assertEquals(0, creators.count());
        assertEquals(0, storedFiles());

        var apply = new CatalogImportCommand(importer, catalog, resolver, springPortraits, archive,
                prepared, "metadata/catalog.json", "import", "");
        assertThrows(IllegalStateException.class, () -> apply.run(null));
        assertEquals("Pieśń", media.findAll().getFirst().getTitle());
        var artist = creators.findAll().stream().filter(c -> c.getDisplayName().equals(ARTIST.name())).findFirst().orElseThrow();
        mvc.perform(get("/api/v1/creators/{id}/portrait", artist.getId()))
                .andExpect(status().isOk()).andExpect(content().bytes(WEBP));
    }

    private static Recording entry(String slug, String title, String source, Person... artists) {
        return new Recording(slug, title, source, 12345L, true, AUTHOR, List.of(artists), null, false, List.of());
    }

    private void saveTracks(MediaItem mediaItem) {
        transcripts.save(new Transcript(mediaItem, "pl", "Wers PL", null, TranscriptStatus.DRAFT, true));
        var translation = new Transcript(mediaItem, "en", "EN line", "Tłumacz", TranscriptStatus.VERIFIED, true);
        translation.addSegment("EN line", 100L, 300L);
        transcripts.save(translation);
    }

    private long count(String sql) {
        return jdbc.queryForObject(sql, Long.class);
    }

    private long storedFiles() throws IOException {
        try (var files = Files.list(root.resolve("media"))) {
            return files.count();
        }
    }

    private static byte[] video(int marker) {
        return new byte[] {0, 0, 0, 24, 'f', 't', 'y', 'p', 'i', 's', 'o', 'm',
                0, 0, 0, (byte) marker, 'i', 's', 'o', 'm', 'a', 'v', 'c', '1'};
    }
}
