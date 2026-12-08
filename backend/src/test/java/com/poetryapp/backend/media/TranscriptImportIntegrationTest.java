package com.poetryapp.backend.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;

import com.poetryapp.backend.catalog.domain.Creator;
import com.poetryapp.backend.catalog.domain.LiteraryWork;
import com.poetryapp.backend.catalog.domain.MediaItem;
import com.poetryapp.backend.catalog.domain.MediaSourceType;
import com.poetryapp.backend.catalog.domain.MediaType;
import com.poetryapp.backend.catalog.domain.PublicationStatus;
import com.poetryapp.backend.catalog.domain.Transcript;
import com.poetryapp.backend.catalog.domain.TranscriptStatus;
import com.poetryapp.backend.catalog.repository.CreatorRepository;
import com.poetryapp.backend.catalog.repository.LiteraryWorkRepository;
import com.poetryapp.backend.catalog.repository.MediaItemRepository;
import com.poetryapp.backend.catalog.repository.TranscriptRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:transcript-import-test;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class TranscriptImportIntegrationTest {

    private static final String MANIFEST = "metadata/test-tracks.json";
    private static final String WORK = "tekst-probny";
    private static final String PL = "  Zażółć, gęślą!\r\nMiękki dźwięk.\r\n\r\nTrzeci wers…  \r\n";
    private static final String EN = "First sample line.\n\nAnother sample line!\n";
    private static final String TRANSLATOR = "Łucja Próbna i Jan Próbny";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @TempDir Path prepared;
    @Autowired TranscriptImportService importer;
    @Autowired CreatorRepository creators;
    @Autowired LiteraryWorkRepository works;
    @Autowired MediaItemRepository media;
    @Autowired TranscriptRepository transcripts;
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;

    private MediaItem recording;

    @BeforeEach
    void prepare() throws Exception {
        works.deleteAll();
        media.deleteAll();
        creators.deleteAll();
        Files.createDirectory(prepared.resolve("metadata"));
        Files.createDirectory(prepared.resolve("transcripts"));
        recording = createRecording("nagranie-testowe", WORK, PublicationStatus.PUBLISHED);
    }

    @Test
    void previewsThenImportsBothLanguagesPreservingTextAndKeepsDraftsPrivate(CapturedOutput output) throws Exception {
        Entry polish = source(recording, WORK, "pl", "transcripts/żółć_pl.txt", PL, null);
        Entry english = source(recording, WORK, "en", "transcripts/sample_en.txt", EN, TRANSLATOR);
        writeManifest(polish, english);

        List<Path> paths;
        try (var files = Files.walk(prepared)) {
            paths = files.sorted().toList();
        }
        run("preview");
        try (var files = Files.walk(prepared)) {
            assertThat(files.sorted().toList()).isEqualTo(paths);
        }
        assertThat(Files.readString(prepared.resolve(polish.source()))).isEqualTo(PL);
        assertThat(Files.readString(prepared.resolve(english.source()))).isEqualTo(EN);
        assertThat(transcripts.count()).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM transcript_segment", Integer.class)).isZero();
        assertThat(output).contains("PLAN track=1 mediaId=" + recording.getId(),
                "title=\"Testowe nagranie-testowe\" language=pl source=\"transcripts/żółć_pl.txt\" characters="
                        + PL.length() + " segments=3",
                "plan=2 applied=0 unchanged=0 conflicts=0 errors=0 recordings=1 pl=1 en=1");

        run("import");
        assertThat(media.count()).isEqualTo(1);
        assertThat(works.count()).isEqualTo(1);
        assertThat(creators.count()).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM work_recording", Integer.class)).isEqualTo(1);
        assertThat(output).contains("plan=0 applied=2 unchanged=0 conflicts=0 errors=0 recordings=1 pl=1 en=1")
                .doesNotContain("Zażółć", "Another sample line!", TRANSLATOR);

        List<Map<String, Object>> saved = tracks();
        assertThat(saved).hasSize(2).allSatisfy(track -> {
            assertThat(track.get("verification_status")).isEqualTo("DRAFT");
            assertThat(track.get("public_visible")).isEqualTo(false);
            assertThat(track.get("start_offset_ms")).isEqualTo(0L);
        });
        assertThat(saved.get(0)).containsEntry("full_text", EN).containsEntry("translator_name", TRANSLATOR);
        assertThat(saved.get(1)).containsEntry("full_text", PL).containsEntry("translator_name", null);
        assertThat(segmentsFor("pl")).containsExactly(
                segment(0, "  Zażółć, gęślą!"), segment(1, "Miękki dźwięk."), segment(2, "Trzeci wers…  "));
        assertThat(segmentsFor("en")).containsExactly(segment(0, "First sample line."), segment(1, "Another sample line!"));
        assertThat(media.findById(recording.getId()).orElseThrow().getTranscriptStatus())
                .isEqualTo(TranscriptStatus.VERIFIED);

        var segments = segmentSnapshot();
        run("import");
        assertThat(tracks()).isEqualTo(saved);
        assertThat(segmentSnapshot()).isEqualTo(segments);
        assertThat(output).contains("plan=0 applied=0 unchanged=2 conflicts=0 errors=0");
        mvc.perform(get("/api/v1/media/{id}/transcripts", recording.getId()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/v1/media/{id}/transcript", recording.getId())).andExpect(status().isNotFound());
    }

    @Test
    void preservesPrivateDraftsAndPublicTimingEvenWhenAnotherEntryCanBeImported(CapturedOutput output) throws Exception {
        Transcript publicTrack = new Transcript(recording, "pl", PL, null, TranscriptStatus.VERIFIED, true);
        publicTrack.setStartOffsetMs(700);
        publicTrack.addSegment("Istniejący segment.", 1000L, 2200L);
        Transcript draft = new Transcript(recording, "en", "Existing private content.", null, TranscriptStatus.DRAFT, false);
        draft.addSegment("Existing private content.", 200L, 400L);
        transcripts.saveAllAndFlush(List.of(publicTrack, draft));
        var existingTracks = tracks();
        var existingSegments = segmentSnapshot();

        MediaItem other = createRecording("drugie-nagranie", "inny-tekst", PublicationStatus.PUBLISHED);
        Entry identical = source(recording, WORK, "pl", "transcripts/same.txt", PL, null);
        Entry conflict = source(recording, WORK, "en", "transcripts/conflict.txt", EN, null);
        Entry good = source(other, "inny-tekst", "en", "transcripts/other.txt", EN, null);
        writeManifest(identical, conflict, good);
        assertThatThrownBy(() -> run("import")).isInstanceOf(IllegalStateException.class);
        assertThat(output).contains("UNCHANGED track=1", "CONFLICT track=2", "APPLIED track=3");
        assertThat(tracks()).containsAll(existingTracks).hasSize(3);
        assertThat(segmentSnapshot()).containsAll(existingSegments).hasSize(4);
        assertThat(media.findById(recording.getId()).orElseThrow().getTranscriptStatus())
                .isEqualTo(TranscriptStatus.VERIFIED);
        mvc.perform(get("/api/v1/media/{id}/transcripts", recording.getId()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("VERIFIED"))
                .andExpect(jsonPath("$[0].startOffsetMs").value(700))
                .andExpect(jsonPath("$[0].segments[0].startMs").value(1000))
                .andExpect(jsonPath("$[0].segments[0].endMs").value(2200));
        mvc.perform(get("/api/v1/media/{id}/transcript", recording.getId()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.languageCode").value("pl"));
    }

    @Test
    void reportsBadEntriesWithoutBlockingAValidTrack(CapturedOutput output) throws Exception {
        MediaItem archived = createRecording("wycofane", "tekst-wycofany", PublicationStatus.ARCHIVED);
        MediaItem processing = createRecording("robocze", "tekst-roboczy", PublicationStatus.PROCESSING);
        Entry valid = source(recording, WORK, "pl", "transcripts/valid.txt", PL, null);
        byte[] malformed = {(byte) 0xC3, 0x28};
        Files.write(prepared.resolve("transcripts/encoding.txt"), malformed);
        Entry empty = source(recording, WORK, "en", "transcripts/empty.txt", " \r\n\t\r\n", null);
        writeManifest(
                new Entry("1-2-3-4-5", WORK, "en", valid.source(), valid.sha256(), null),
                new Entry(UUID.randomUUID().toString(), WORK, "en", valid.source(), valid.sha256(), null),
                valid.withTarget(recording, "tekst-wycofany", "en"),
                new Entry(valid.mediaId(), WORK, "de", valid.source(), valid.sha256(), null),
                valid.withTarget(archived, "tekst-wycofany", "en"),
                valid.withTarget(processing, "tekst-roboczy", "en"),
                valid);
        assertThatThrownBy(() -> run("import")).isInstanceOf(IllegalStateException.class);
        assertThat(output).contains("Expected a canonical mediaId UUID", "Recording not found", "not linked to workSlug",
                "Expected languageCode pl or en", "Recording is ARCHIVED", "Recording is PROCESSING",
                "applied=1 unchanged=0 conflicts=0 errors=6");
        assertThat(tracks()).hasSize(1);

        for (Entry bad : List.of(
                new Entry(valid.mediaId(), WORK, "en", "transcripts/missing.txt", valid.sha256(), null),
                new Entry(valid.mediaId(), WORK, "en", "transcripts/encoding.txt", sha256(malformed), null),
                new Entry(valid.mediaId(), WORK, "en", valid.source(), "0".repeat(64), null),
                new Entry(valid.mediaId(), WORK, "en", valid.source(), "not-a-hash", null),
                empty)) {
            writeManifest(bad);
            assertThatThrownBy(() -> run("import")).isInstanceOf(IllegalStateException.class);
        }
        assertThat(output).contains("NOT_FOUND", "Invalid UTF-8", "SHA-256 mismatch",
                "Expected a 64-digit SHA-256", "Text is empty");
        assertThat(tracks()).hasSize(1);
    }

    @Test
    void rejectsBothCopiesOfADuplicateEvenWhenOneHasAnInvalidChecksum(CapturedOutput output) throws Exception {
        Entry valid = source(recording, WORK, "pl", "transcripts/valid.txt", PL, null);
        Entry duplicate = new Entry(valid.mediaId().toUpperCase(Locale.ROOT), WORK, "pl",
                valid.source(), "invalid", null);
        writeManifest(valid, duplicate);
        assertThatThrownBy(() -> run("import")).isInstanceOf(IllegalStateException.class);
        assertThat(output).contains("Repeated mediaId and languageCode pair", "applied=0 unchanged=0 conflicts=0 errors=2");
        assertThat(tracks()).isEmpty();
    }

    @Test
    void rollsBackTheTrackIfASegmentCannotBeSaved(CapturedOutput output) throws Exception {
        Entry polish = source(recording, WORK, "pl", "transcripts/rollback.txt", "Pierwszy\nOdrzucony\n", null);
        Entry english = source(recording, WORK, "en", "transcripts/committed.txt", EN, null);
        writeManifest(polish, english);

        jdbc.execute("""
                ALTER TABLE transcript_segment ADD CONSTRAINT transcript_import_test_reject
                CHECK (segment_text <> 'Odrzucony')
                """);
        try {
            assertThatThrownBy(() -> run("import")).isInstanceOf(IllegalStateException.class);
        } finally {
            jdbc.execute("ALTER TABLE transcript_segment DROP CONSTRAINT transcript_import_test_reject");
        }
        assertThat(output).contains("Database operation failed", "applied=1 unchanged=0 conflicts=0 errors=1");
        assertThat(tracks()).singleElement().satisfies(track -> assertThat(track.get("language_code")).isEqualTo("en"));
        assertThat(segmentSnapshot()).hasSize(2);
    }

    @ParameterizedTest
    @ValueSource(strings = {"transcripts/../metadata/probe.txt", "transcripts/link.txt",
            "transcripts/folder/probe.txt", "transcripts/oversize.txt", "transcripts/probe.md"})
    void rejectsUnsafeSources(String source) throws Exception {
        Path target = prepared.resolve("metadata/probe.txt");
        Files.writeString(target, EN);
        Files.writeString(prepared.resolve("transcripts/probe.md"), EN);
        Files.writeString(prepared.resolve("transcripts/oversize.txt"), "a".repeat(256 * 1024 + 1));
        Files.createSymbolicLink(prepared.resolve("transcripts/link.txt"), target);
        Files.createSymbolicLink(prepared.resolve("transcripts/folder"), target.getParent());
        writeManifest(new Entry(recording.getId().toString(), WORK, "en", source,
                sha256(EN.getBytes(StandardCharsets.UTF_8)), null));
        assertThatThrownBy(() -> run("import")).isInstanceOf(IllegalStateException.class);
        assertThat(tracks()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"version\":2,\"tracks\":[]}", "{\"version\":1,\"version\":1,\"tracks\":[]}",
            "{\"version\":1,\"tracks\":{}}"})
    void rejectsInvalidManifests(String json) throws Exception {
        Files.writeString(prepared.resolve(MANIFEST), json);
        assertThatThrownBy(() -> run("import")).isInstanceOf(IOException.class);
        assertThat(tracks()).isEmpty();
    }

    @Test
    void serializesCompetingImportsForTheSameRecording() throws Exception {
        Entry entry = source(recording, WORK, "pl", "transcripts/retry.txt", PL, null);
        writeManifest(entry);
        try (var threads = Executors.newFixedThreadPool(2)) {
            var first = threads.submit(() -> { run("import"); return null; });
            var second = threads.submit(() -> { run("import"); return null; });
            first.get();
            second.get();
        }
        assertThat(tracks()).hasSize(1);
        assertThat(segmentsFor("pl")).hasSize(3);
    }

    private MediaItem createRecording(String slug, String workSlug, PublicationStatus status) {
        MediaItem item = new MediaItem("Testowe " + slug, slug, MediaType.AUDIO,
                MediaSourceType.LOCAL_FILE, null, null, slug + ".mp3", "audio/mpeg", null, null, null,
                status, TranscriptStatus.VERIFIED);
        if (status == PublicationStatus.PUBLISHED) {
            item.publish();
        }
        media.saveAndFlush(item);
        Creator author = creators.saveAndFlush(new Creator("Twórca " + workSlug, null));
        LiteraryWork work = new LiteraryWork(workSlug, "Utwór " + workSlug, null, author);
        work.addRecording(item);
        work.publish();
        works.saveAndFlush(work);
        return item;
    }

    private void run(String mode) throws Exception {
        new TranscriptImportCommand(importer, prepared, MANIFEST, mode, "secure").run(new DefaultApplicationArguments());
    }

    private List<Map<String, Object>> tracks() {
        return jdbc.queryForList("""
                SELECT * FROM transcript ORDER BY language_code, id
                """);
    }

    private List<Map<String, Object>> segmentSnapshot() {
        return jdbc.queryForList("SELECT * FROM transcript_segment ORDER BY id");
    }

    private List<Segment> segmentsFor(String language) {
        return jdbc.query("""
                SELECT sequence_number, segment_text, start_ms, end_ms
                FROM transcript_segment JOIN transcript ON transcript.id = transcript_id
                WHERE media_item_id = ? AND language_code = ?
                ORDER BY sequence_number
                """, (rs, row) -> new Segment(rs.getInt(1), rs.getString(2),
                        rs.getObject(3, Long.class), rs.getObject(4, Long.class)), recording.getId(), language);
    }

    private static Segment segment(int number, String text) {
        return new Segment(number, text, null, null);
    }

    private Entry source(MediaItem target, String workSlug, String language, String path, String text, String translator)
            throws Exception {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        Files.write(prepared.resolve(path), bytes);
        return new Entry(target.getId().toString(), workSlug, language, path, sha256(bytes), translator);
    }

    private void writeManifest(Entry... entries) throws Exception {
        Files.write(prepared.resolve(MANIFEST), JSON.writeValueAsBytes(Map.of("version", 1, "tracks", entries)));
    }

    private static String sha256(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private record Entry(String mediaId, String workSlug, String languageCode, String source,
                         String sha256, String translatorName) {
        Entry withTarget(MediaItem item, String slug, String language) {
            return new Entry(item.getId().toString(), slug, language, source, sha256, translatorName);
        }
    }

    private record Segment(int sequenceNumber, String text, Long startMs, Long endMs) {}
}
