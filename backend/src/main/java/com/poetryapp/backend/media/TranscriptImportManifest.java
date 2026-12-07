package com.poetryapp.backend.media;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

final class TranscriptImportManifest {

    private static final int MAX_TRACKS = 1000;
    private static final Set<String> LANGUAGES = Set.of("pl", "en");
    private static final JsonMapper JSON = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    static List<Entry> read(TranscriptImportFiles files, String name) throws IOException {
        JsonNode manifest;
        try {
            manifest = JSON.readTree(files.readManifest(name));
        } catch (JacksonException exception) {
            throw new IOException("Invalid transcript manifest JSON");
        }
        if (manifest == null || !manifest.isObject() || manifest.size() != 2
                || !manifest.path("version").isIntegralNumber() || !manifest.path("version").canConvertToInt()
                || manifest.path("version").intValue() != 1) {
            throw new IOException("Expected a transcript manifest with version 1 and a tracks array");
        }
        JsonNode tracks = manifest.path("tracks");
        if (!tracks.isArray() || tracks.isEmpty() || tracks.size() > MAX_TRACKS) {
            throw new IOException("Expected between 1 and 1000 manifest tracks");
        }
        List<Entry> entries = new ArrayList<>();
        tracks.forEach(node -> entries.add(new Entry(node)));
        return entries;
    }

    record Key(UUID mediaId, String language) {}

    record Track(Key key, String workSlug, String source, String sha256, String translatorName) {}

    record Entry(JsonNode node) {
        String field(String field) {
            JsonNode value = node.path(field);
            return value.isString() ? value.stringValue() : "";
        }

        Key key() {
            String mediaId = field("mediaId");
            if (!mediaId.matches("[0-9a-fA-F]{8}(?:-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}")) {
                throw new IllegalArgumentException("Expected a canonical mediaId UUID");
            }
            String language = field("languageCode");
            if (!LANGUAGES.contains(language)) {
                throw new IllegalArgumentException("Expected languageCode pl or en");
            }
            return new Key(UUID.fromString(mediaId), language);
        }

        Track track(Key key) {
            String workSlug = field("workSlug");
            if (workSlug.isBlank() || workSlug.length() > 160 || workSlug.indexOf(0) >= 0) {
                throw new IllegalArgumentException("Invalid workSlug");
            }
            String source = field("source");
            if (source.isBlank()) {
                throw new IllegalArgumentException("Expected a source path");
            }
            String sha256 = field("sha256");
            if (!sha256.matches("[0-9a-fA-F]{64}")) {
                throw new IllegalArgumentException("Expected a 64-digit SHA-256");
            }
            JsonNode translator = node.path("translatorName");
            if (!translator.isNull() && !translator.isString()) {
                throw new IllegalArgumentException("Expected translatorName as text or null");
            }
            String name = translator.stringValue();
            if (name != null && (name.codePointCount(0, name.length()) > 200 || name.indexOf(0) >= 0
                    || !StandardCharsets.UTF_8.newEncoder().canEncode(name))) {
                throw new IllegalArgumentException("Invalid translatorName");
            }
            if (node.size() != 6) {
                throw new IllegalArgumentException("Unexpected track fields");
            }
            return new Track(key, workSlug, source, sha256, name);
        }
    }
}
