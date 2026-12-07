package com.poetryapp.backend.catalog.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class CreatorPortraitStorage {

    private static final int MAX_BYTES = 5 * 1024 * 1024;
    private static final Pattern STORAGE_KEY = Pattern.compile("[0-9a-f]{64}\\.webp");
    private static final int RIFF = 0x52494646;
    private static final int WEBP = 0x57454250;
    private static final int VP8 = 0x56503820;
    private static final int VP8L = 0x5650384c;
    private static final int VP8X = 0x56503858;

    private final Path directory;

    public CreatorPortraitStorage(@Value("${app.media.storage-dir:/data/media}") String mediaDirectory) {
        this.directory = Path.of(mediaDirectory).toAbsolutePath().normalize().resolve("portraits");
    }

    byte[] read(String key) throws IOException {
        if (!STORAGE_KEY.matcher(key).matches() || !Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Portrait unavailable");
        }
        return readWebp(directory.resolve(key));
    }

    void store(String key, byte[] bytes) throws IOException {
        Files.createDirectories(directory);
        if (!Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Portrait directory is unavailable");
        }
        Path target = directory.resolve(key);
        if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
            if (!Arrays.equals(bytes, readWebp(target))) {
                throw new IOException("Existing portrait does not match the SHA-256 key");
            }
            return;
        }

        // Publish complete files only. Concurrent imports with the same key write identical bytes.
        Path staging = Files.createTempFile(directory, ".portrait-", ".part");
        try {
            Files.write(staging, bytes);
            Files.move(staging, target, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(staging);
        }
    }

    static String keyFor(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)) + ".webp";
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    static byte[] readWebp(Path file) throws IOException {
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("File is missing or is not a regular file");
        }
        byte[] bytes;
        try (InputStream input = Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS)) {
            bytes = input.readNBytes(MAX_BYTES + 1);
        }
        if (bytes.length > MAX_BYTES) {
            throw new IOException("Portrait exceeds 5 MiB");
        }
        if (!hasWebpHeader(bytes)) {
            throw new IOException("Invalid WebP header");
        }
        return bytes;
    }

    private static boolean hasWebpHeader(byte[] bytes) {
        if (bytes.length <= 20) {
            return false;
        }
        ByteBuffer header = ByteBuffer.wrap(bytes);
        int format = header.getInt(12);
        if (header.getInt(0) != RIFF || header.getInt(8) != WEBP
                || (format != VP8 && format != VP8L && format != VP8X)) {
            return false;
        }
        header.order(ByteOrder.LITTLE_ENDIAN);
        long chunkSize = Integer.toUnsignedLong(header.getInt(16));
        return header.getInt(4) == bytes.length - 8
                && chunkSize > 0 && chunkSize + (chunkSize % 2) <= bytes.length - 20;
    }
}
