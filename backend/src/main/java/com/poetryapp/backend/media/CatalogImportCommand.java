package com.poetryapp.backend.media;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.poetryapp.backend.catalog.service.CreatorPortraitImportService;
import com.poetryapp.backend.media.CatalogImportManifest.Portrait;
import com.poetryapp.backend.media.CatalogImportManifest.Recording;
import com.poetryapp.backend.media.MediaImportService.PreparedSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.catalog.manifest")
public class CatalogImportCommand implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CatalogImportCommand.class);
    private static final Set<String> MODES = Set.of("preview", "import", "portraits", "archive-preview", "archive");

    private final MediaImportService media;
    private final CatalogRecordingImportService recordings;
    private final CatalogCreatorResolver creators;
    private final CreatorPortraitImportService portraits;
    private final CatalogArchiveService archive;
    private final Path prepared;
    private final String manifestName;
    private final String mode;
    private final String approval;

    CatalogImportCommand(MediaImportService media, CatalogRecordingImportService recordings,
            CatalogCreatorResolver creators, CreatorPortraitImportService portraits, CatalogArchiveService archive,
            @Value("${app.catalog.prepared-dir:/data/prepared}") Path prepared,
            @Value("${app.catalog.manifest}") String manifestName,
            @Value("${app.catalog.mode:preview}") String mode,
            @Value("${app.catalog.archive-approval:}") String approval) {
        this.media = media;
        this.recordings = recordings;
        this.creators = creators;
        this.portraits = portraits;
        this.archive = archive;
        this.prepared = prepared.toAbsolutePath().normalize();
        this.manifestName = manifestName;
        this.mode = mode;
        this.approval = approval;
    }

    public static void validateEnvironment(Environment environment) {
        if (!environment.containsProperty("app.catalog.manifest")) {
            return;
        }
        if (!"none".equalsIgnoreCase(environment.getProperty("spring.main.web-application-type"))
                || !"false".equalsIgnoreCase(environment.getProperty("spring.flyway.enabled"))
                || environment.containsProperty("app.import.filename")
                || environment.containsProperty("app.portraits.import-manifest")) {
            throw new IllegalArgumentException("Catalog maintenance requires a non-web launch with Flyway disabled "
                    + "and no legacy media or portrait command. Deploy the migrations first.");
        }
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        if (!MODES.contains(mode)) {
            throw new IllegalArgumentException("Catalog mode must be one of " + MODES);
        }
        CatalogImportManifest manifest = CatalogImportManifest.read(prepared, manifestName);
        boolean preview = mode.equals("preview");
        boolean importing = mode.equals("import");
        int failures = 0;
        log.info("Catalog {} from {}", mode, manifestName);
        if (preview) {
            manifest.inventory().forEach(hint -> {
                List<String> matches = recordings.inventory(hint);
                log.info("INVENTORY {}: {} possible match(es)", hint.label(), matches.size());
                matches.forEach(match -> log.info("INVENTORY {}", match));
            });
        }
        if (preview || importing) {
            failures += processRecordings(manifest.recordings(), preview);
        }
        if (preview || importing || mode.equals("portraits")) {
            failures += processPortraits(manifest.portraits(), preview);
        }
        if ((preview && !manifest.archiveArtists().isEmpty()) || mode.equals("archive-preview") || mode.equals("archive")) {
            CatalogArchiveService.Plan plan = mode.equals("archive")
                    ? archive.archive(manifest.archiveArtists(), approval) : archive.preview(manifest.archiveArtists());
            reportArchive(plan);
        }
        log.info("Catalog {} complete, errors={}", mode, failures);
        if (failures != 0) {
            throw new IllegalStateException("Catalog maintenance reported errors. See the per-entry results.");
        }
    }

    private int processRecordings(List<Recording> entries, boolean preview) {
        List<Inspected> inspected = new ArrayList<>();
        Map<String, Integer> hashes = new HashMap<>();
        int errors = 0;
        int deferred = 0;
        int completed = 0;
        for (Recording entry : entries) {
            if (!entry.confirmed() && !preview) {
                log.info("DEFERRED {}: metadata requires confirmation", entry.source());
                deferred++;
                continue;
            }
            try {
                PreparedSource source = media.inspectPrepared(prepared, entry.source());
                inspected.add(new Inspected(entry, source));
                if (entry.confirmed()) {
                    hashes.merge(source.sha256(), 1, Integer::sum);
                }
            } catch (IOException | IllegalArgumentException exception) {
                if (entry.confirmed()) {
                    log.warn("ERROR recording {}: {}", entry.source(), exception.getMessage());
                    errors++;
                } else {
                    log.info("DEFERRED {}: unconfirmed metadata, source check: {}", entry.source(), exception.getMessage());
                    deferred++;
                }
            }
        }
        for (Inspected row : inspected) {
            Recording entry = row.entry();
            PreparedSource source = row.source();
            if (!entry.confirmed()) {
                log.info("DEFERRED {}: unconfirmed metadata, SHA-256={}, {}", entry.source(),
                        source.sha256(), recordings.exactMatch(source));
                deferred++;
                continue;
            }
            if (hashes.get(source.sha256()) > 1) {
                log.warn("ERROR recording {}: repeated SHA-256 {} in confirmed manifest entries", entry.source(), source.sha256());
                errors++;
                continue;
            }
            try {
                String result = recordings.process(entry, source, preview);
                log.info("{} {} | bytes={} | SHA-256={} | {}", preview ? "PLAN" : "APPLIED",
                        entry.source(), source.source().size(), source.sha256(), result);
                completed++;
            } catch (IOException | IllegalArgumentException exception) {
                log.warn("ERROR recording {}: {}", entry.source(), exception.getMessage());
                errors++;
            }
        }
        log.info("Recordings {}: {}, deferred: {}, errors: {}", preview ? "planned" : "applied", completed, deferred, errors);
        return errors;
    }

    private int processPortraits(List<Portrait> entries, boolean preview) {
        int errors = 0;
        Map<UUID, Integer> occurrences = new HashMap<>();
        List<ResolvedPortrait> resolved = new ArrayList<>();
        for (Portrait entry : entries) {
            try {
                var creator = creators.resolve(entry.creator());
                if (creator.isEmpty()) {
                    if (preview) {
                        portraits.validateSource(prepared, entry.source());
                    }
                    log.info("DEFERRED portrait {}: creator {} is not in the catalog", entry.source(), entry.creator().name());
                    continue;
                }
                var existing = creator.orElseThrow();
                resolved.add(new ResolvedPortrait(entry.source(), existing.getId(), existing.getDisplayName()));
                occurrences.merge(existing.getId(), 1, Integer::sum);
            } catch (IOException | IllegalArgumentException exception) {
                log.warn("ERROR portrait {}: {}", entry.source(), exception.getMessage());
                errors++;
            }
        }
        int completed = 0;
        for (ResolvedPortrait entry : resolved) {
            try {
                if (occurrences.get(entry.id()) > 1) {
                    throw new IllegalArgumentException("Creator has more than one portrait entry");
                }
                portraits.importPortrait(entry.id(), entry.displayName(), prepared, entry.source(), preview);
                log.info("{} portrait {} → {} [{}]", preview ? "PLAN" : "APPLIED", entry.source(),
                        entry.displayName(), entry.id());
                completed++;
            } catch (IOException | IllegalArgumentException exception) {
                log.warn("ERROR portrait {}: {}", entry.source(), exception.getMessage());
                errors++;
            }
        }
        log.info("Portraits {}: {}, errors: {}", preview ? "planned" : "applied", completed, errors);
        return errors;
    }

    private static void reportArchive(CatalogArchiveService.Plan plan) {
        plan.candidates().forEach(item -> {
            String action = switch (item.status()) {
                case PUBLISHED -> item.shared() ? "REVIEW shared artist" : "archive";
                case ARCHIVED -> "already archived";
                default -> "leave unchanged";
            };
            log.info("ARCHIVE {} | {} | {} | {} | {}", item.id(), item.title(), item.status(), action, item.credits());
        });
        log.info("ARCHIVE approval={} | changed={}", plan.approval(), plan.archived());
    }

    private record Inspected(Recording entry, PreparedSource source) {}

    private record ResolvedPortrait(String source, UUID id, String displayName) {}
}
