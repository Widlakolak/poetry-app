package com.poetryapp.backend.media;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

record CatalogImportManifest(
        int version, List<Recording> recordings, List<Portrait> portraits,
        List<Person> archiveArtists, List<InventoryHint> inventory) {

    private static final long MAX_MANIFEST_BYTES = 256 * 1024;

    CatalogImportManifest {
        recordings = orEmpty(recordings);
        portraits = orEmpty(portraits);
        archiveArtists = orEmpty(archiveArtists);
        inventory = orEmpty(inventory);
    }

    record Person(String name, UUID id) {}

    record Recording(
            String slug, String title, String source, Long durationMs, Boolean confirmed,
            Person author, List<Person> artists, UUID existingMediaId,
            Boolean allowNewVersion, List<String> reviewHints) {
        Recording {
            confirmed = Boolean.TRUE.equals(confirmed);
            allowNewVersion = Boolean.TRUE.equals(allowNewVersion);
            artists = orEmpty(artists);
            reviewHints = orEmpty(reviewHints);
        }
    }

    record Portrait(Person creator, String source) {}

    record InventoryHint(String label, List<String> terms, Long durationMs) {
        InventoryHint {
            terms = orEmpty(terms);
        }
    }

    static CatalogImportManifest read(Path prepared, String relativeName) throws IOException {
        if (!relativeName.matches("metadata/[a-zA-Z0-9][a-zA-Z0-9._-]*\\.json")) {
            throw new IllegalArgumentException("Expected a JSON manifest filename under metadata/");
        }
        Path path = prepared.resolve(relativeName);
        if (!Files.isDirectory(prepared, LinkOption.NOFOLLOW_LINKS)
                || !Files.isDirectory(path.getParent(), LinkOption.NOFOLLOW_LINKS)
                || !Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Catalog manifest is missing, is not a regular file, or is a symbolic link");
        }
        var mapper = JsonMapper.builder()
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .build();
        try (var input = Files.newInputStream(path, LinkOption.NOFOLLOW_LINKS)) {
            byte[] data = input.readNBytes((int) MAX_MANIFEST_BYTES + 1);
            if (data.length > MAX_MANIFEST_BYTES) {
                throw new IOException("Catalog manifest exceeds 256 KiB");
            }
            CatalogImportManifest manifest = mapper.readValue(data, CatalogImportManifest.class);
            if (manifest == null || manifest.version() != 1) {
                throw new IllegalArgumentException("Expected catalog manifest version 1");
            }
            return manifest;
        }
    }

    private static <T> List<T> orEmpty(List<T> values) {
        return values == null ? List.of() : List.copyOf(values);
    }
}
