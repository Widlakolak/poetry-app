package com.poetryapp.backend.catalog.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.portraits.import-manifest")
public class CreatorPortraitImportCommand implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CreatorPortraitImportCommand.class);

    private final CreatorPortraitImportService importer;
    private final Path manifest;
    private final boolean dryRun;

    public CreatorPortraitImportCommand(
            CreatorPortraitImportService importer,
            @Value("${app.portraits.import-manifest}") Path manifest,
            @Value("${app.portraits.dry-run:true}") boolean dryRun) {
        this.importer = importer;
        this.manifest = manifest.toAbsolutePath().normalize();
        this.dryRun = dryRun;
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        List<Entry> entries = new ArrayList<>();
        Map<UUID, Integer> occurrences = new HashMap<>();
        int skipped = 0;
        Path prepared = manifest.getParent();
        if (!Files.isDirectory(prepared, LinkOption.NOFOLLOW_LINKS)
                || !Files.isRegularFile(manifest, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Portrait manifest must be a regular file inside prepared/");
        }
        try (var input = Files.newInputStream(manifest, LinkOption.NOFOLLOW_LINKS);
             var reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            int number = 0;
            while ((line = reader.readLine()) != null) {
                number++;
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                try {
                    Entry entry = parseEntry(number, line);
                    entries.add(entry);
                    occurrences.merge(entry.id(), 1, Integer::sum);
                } catch (IllegalArgumentException exception) {
                    log.warn("Skipping portrait at line {}: {}", number, exception.getMessage());
                    skipped++;
                }
            }
        }
        int processed = 0;
        for (Entry entry : entries) {
            if (occurrences.get(entry.id()) > 1) {
                log.warn("Skipping portrait at line {}: duplicate creator UUID {}", entry.line(), entry.id());
                skipped++;
                continue;
            }
            try {
                importer.importPortrait(entry.id(), entry.displayName(), prepared, entry.source(), dryRun);
                log.info("{} portrait for {}", dryRun ? "Validated" : "Assigned", entry.id());
                processed++;
            } catch (IOException | IllegalArgumentException exception) {
                log.warn("Skipping portrait at line {} for {}: {}", entry.line(), entry.id(), exception.getMessage());
                skipped++;
            }
        }
        log.info("Portraits {}: {}, skipped: {}", dryRun ? "validated" : "assigned", processed, skipped);
        if (skipped > 0 || entries.isEmpty()) {
            throw new IllegalStateException("Portrait manifest is empty or contains skipped entries");
        }
    }

    private static Entry parseEntry(int number, String line) {
        String[] fields = line.split("\t", -1);
        if (fields.length != 3 || fields[1].isBlank() || fields[2].isBlank()) {
            throw new IllegalArgumentException("Expected UUID, display name and source separated by tabs");
        }
        UUID id = UUID.fromString(fields[0]);
        if (!id.toString().equalsIgnoreCase(fields[0])) {
            throw new IllegalArgumentException("Expected a canonical UUID");
        }
        return new Entry(number, id, fields[1], fields[2]);
    }

    private record Entry(int line, UUID id, String displayName, String source) {
    }
}
