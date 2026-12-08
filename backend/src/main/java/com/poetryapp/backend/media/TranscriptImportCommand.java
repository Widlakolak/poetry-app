package com.poetryapp.backend.media;

import java.io.IOException;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.poetryapp.backend.media.TranscriptImportFiles.AccessMode;
import com.poetryapp.backend.media.TranscriptImportManifest.Entry;
import com.poetryapp.backend.media.TranscriptImportManifest.Key;
import com.poetryapp.backend.media.TranscriptImportManifest.Track;
import com.poetryapp.backend.media.TranscriptImportService.Result;
import com.poetryapp.backend.media.TranscriptImportService.Status;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionException;

@Component
@ConditionalOnProperty(name = "app.transcripts.manifest")
public class TranscriptImportCommand implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(TranscriptImportCommand.class);
    private static final Set<String> MODES = Set.of("preview", "import");

    private final TranscriptImportService importer;
    private final TranscriptImportFiles files;
    private final String manifestName;
    private final boolean preview;

    TranscriptImportCommand(TranscriptImportService importer,
            @Value("${app.transcripts.prepared-dir:/data/prepared}") Path prepared,
            @Value("${app.transcripts.manifest}") String manifestName,
            @Value("${app.transcripts.mode:preview}") String mode,
            @Value("${app.transcripts.file-access:secure}") String fileAccess) {
        this.importer = importer;
        this.files = new TranscriptImportFiles(prepared, AccessMode.fromProperty(fileAccess));
        this.manifestName = manifestName;
        if (!MODES.contains(mode)) {
            throw new IllegalArgumentException("Transcript mode must be preview or import");
        }
        this.preview = mode.equals("preview");
    }

    public static void configureEnvironment(ConfigurableEnvironment environment) {
        if (!environment.containsProperty("app.transcripts.manifest")) {
            return;
        }
        if (!"none".equalsIgnoreCase(environment.getProperty("spring.main.web-application-type"))
                || !"false".equalsIgnoreCase(environment.getProperty("spring.flyway.enabled"))
                || !Set.of("validate", "none").contains(environment.getProperty("spring.jpa.hibernate.ddl-auto", "validate"))
                || !"never".equalsIgnoreCase(environment.getProperty("spring.sql.init.mode", "never"))) {
            throw new IllegalArgumentException("Transcript maintenance requires a non-web launch with Flyway "
                    + "disabled and no schema or data initialization. Deploy the migrations first.");
        }
        // PostgreSQL may include the complete failed row in constraint error details.
        environment.getPropertySources().addFirst(new MapPropertySource("transcript-import", Map.of(
                "spring.sql.init.mode", "never",
                "spring.datasource.hikari.data-source-properties[logServerErrorDetail]", "false")));
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        List<Entry> entries;
        try {
            entries = TranscriptImportManifest.read(files, manifestName);
        } catch (IOException exception) {
            log.error("ERROR manifest={} reason={}", logField(manifestName), exception.getMessage());
            throw exception;
        }
        Map<Key, Integer> occurrences = new HashMap<>();
        for (Entry entry : entries) {
            try {
                occurrences.merge(entry.key(), 1, Integer::sum);
            } catch (IllegalArgumentException ignored) {
                // Invalid keys are reported in manifest order below.
            }
        }

        var totals = new EnumMap<Status, Integer>(Status.class);
        Set<UUID> recordings = new HashSet<>();
        int polish = 0;
        int english = 0;
        for (int index = 0; index < entries.size(); index++) {
            Entry entry = entries.get(index);
            Result result = process(entry, occurrences);
            totals.merge(result.status(), 1, Integer::sum);
            if (result.status() == Status.PLAN || result.status() == Status.APPLIED) {
                Key key = entry.key();
                recordings.add(key.mediaId());
                if (key.language().equals("pl")) {
                    polish++;
                } else {
                    english++;
                }
            }
            log.info("{} track={} mediaId={} title=\"{}\" language={} source=\"{}\" characters={} segments={} reason={}",
                    result.status(), index + 1, logField(entry.field("mediaId")), logField(result.title()),
                    logField(entry.field("languageCode")), logField(entry.field("source")),
                    result.characters(), result.segments(), logField(result.reason()));
        }
        int conflicts = totals.getOrDefault(Status.CONFLICT, 0);
        int errors = totals.getOrDefault(Status.ERROR, 0);
        log.info("Transcript summary mode={} plan={} applied={} unchanged={} conflicts={} errors={} recordings={} pl={} en={}",
                preview ? "preview" : "import", totals.getOrDefault(Status.PLAN, 0),
                totals.getOrDefault(Status.APPLIED, 0), totals.getOrDefault(Status.UNCHANGED, 0),
                conflicts, errors, recordings.size(), polish, english);
        if (conflicts + errors > 0) {
            throw new IllegalStateException("Transcript command completed with conflicts or errors");
        }
    }

    private Result process(Entry entry, Map<Key, Integer> occurrences) {
        Track track;
        try {
            Key key = entry.key();
            if (occurrences.get(key) > 1) {
                return Result.error(null, "Repeated mediaId and languageCode pair");
            }
            track = entry.track(key);
        } catch (IllegalArgumentException exception) {
            return Result.error(null, exception.getMessage());
        }
        try {
            return preview ? importer.preview(track, files) : importer.importTrack(track, files);
        } catch (DataAccessException | TransactionException exception) {
            return Result.error(null, "Database operation failed (" + exception.getClass().getSimpleName() + ")");
        }
    }

    private static String logField(String value) {
        if (value == null || value.isEmpty()) {
            return "-";
        }
        return value.substring(0, Math.min(value.length(), 1024)).replaceAll("[\\p{C}\"]", "?");
    }
}
