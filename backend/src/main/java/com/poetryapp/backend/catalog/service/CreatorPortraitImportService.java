package com.poetryapp.backend.catalog.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.UUID;
import java.util.regex.Pattern;

import com.poetryapp.backend.catalog.domain.Creator;
import com.poetryapp.backend.catalog.repository.CreatorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreatorPortraitImportService {

    private static final Pattern SOURCE_PATH =
            Pattern.compile("(portraits|artist-portraits)/[a-z0-9][a-z0-9_-]*\\.webp");

    private final CreatorRepository creators;
    private final CreatorPortraitStorage storage;

    public CreatorPortraitImportService(CreatorRepository creators, CreatorPortraitStorage storage) {
        this.creators = creators;
        this.storage = storage;
    }

    @Transactional(rollbackFor = IOException.class)
    public void importPortrait(UUID id, String expectedName, Path prepared, String sourcePath, boolean dryRun)
            throws IOException {
        Creator creator = (dryRun ? creators.findById(id) : creators.findByIdForUpdate(id))
                .orElseThrow(() -> new IllegalArgumentException("Creator UUID was not found"));
        if (!creator.getDisplayName().equals(expectedName)) {
            throw new IllegalArgumentException("Display name does not match the creator UUID");
        }
        if (!SOURCE_PATH.matcher(sourcePath).matches()) {
            throw new IllegalArgumentException("Expected a .webp filename under portraits/ or artist-portraits/");
        }
        Path source = prepared.resolve(sourcePath);
        if (!Files.isDirectory(source.getParent(), LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Source directory is missing or is a symbolic link");
        }
        byte[] bytes = CreatorPortraitStorage.readWebp(source);
        String key = CreatorPortraitStorage.keyFor(bytes);
        String existing = creator.getPortraitStorageKey();
        if (existing != null && !existing.equals(key)) {
            throw new IllegalArgumentException("Creator already has a different portrait");
        }
        if (!dryRun) {
            storage.store(key, bytes);
            creator.assignPortrait(key);
        }
    }
}
