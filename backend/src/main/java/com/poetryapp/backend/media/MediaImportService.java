package com.poetryapp.backend.media;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

import com.poetryapp.backend.catalog.domain.MediaItem;
import com.poetryapp.backend.catalog.domain.MediaSourceType;
import com.poetryapp.backend.catalog.domain.MediaType;
import com.poetryapp.backend.catalog.domain.PublicationStatus;
import com.poetryapp.backend.catalog.domain.RecordingSlug;
import com.poetryapp.backend.catalog.domain.TranscriptStatus;
import com.poetryapp.backend.catalog.repository.MediaItemRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class MediaImportService {

    private static final int BUFFER_SIZE = 64 * 1024;

    private final MediaItemRepository mediaItemRepository;
    private final CatalogImportLock lock;
    private final TransactionTemplate transaction;
    private final Path incomingDirectory;
    private final Path mediaDirectory;
    private final long maxFileSizeBytes;

    public MediaImportService(
            MediaItemRepository mediaItemRepository, CatalogImportLock lock, TransactionTemplate transaction,
            @Value("${app.media.incoming-dir:/data/incoming}") String incomingDirectory,
            @Value("${app.media.storage-dir:/data/media}") String mediaDirectory,
            @Value("${app.media.max-file-size-bytes:2147483648}") long maxFileSizeBytes) {
        this.mediaItemRepository = mediaItemRepository;
        this.lock = lock;
        this.transaction = transaction;
        this.incomingDirectory = Path.of(incomingDirectory);
        this.mediaDirectory = Path.of(mediaDirectory);
        this.maxFileSizeBytes = maxFileSizeBytes;
    }

    record Source(Path path, String filename, Format format, long size) {}

    record PreparedSource(Source source, String sha256) {}

    enum Format {
        MP4(".mp4", MediaType.VIDEO, "video/mp4"),
        MP3(".mp3", MediaType.AUDIO, "audio/mpeg");

        private final String extension;
        private final MediaType type;
        private final String mimeType;

        Format(String extension, MediaType type, String mimeType) {
            this.extension = extension;
            this.type = type;
            this.mimeType = mimeType;
        }
    }

    private static final Pattern STORAGE_UUID = Pattern.compile(
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    public MediaItem importMp4(String fileName, String title) throws IOException {
        return importFile(fileName, title, Format.MP4);
    }

    public MediaItem importMp3(String fileName, String title) throws IOException {
        return importFile(fileName, title, Format.MP3);
    }

    private MediaItem importFile(String fileName, String title, Format format) throws IOException {
        validateFilename(fileName, format);
        validateTitle(title);
        requireDirectory(incomingDirectory, "Incoming directory");
        requireDirectory(mediaDirectory, "Media directory");
        Source source = inspect(incomingDirectory.resolve(fileName), format);

        Path staging = Files.createTempFile(mediaDirectory, ".import-", ".part");
        String key = UUID.randomUUID() + format.extension;
        Path target = mediaDirectory.resolve(key);
        try {
            String hash = fingerprint(source, Files.newOutputStream(staging));
            return transaction.execute(status -> {
                lock.acquire();
                var existing = mediaItemRepository.findBySha256(hash);
                if (existing.isPresent()) {
                    return existing.get();
                }

                try {
                    moveStagedFile(staging, target);
                } catch (IOException exception) {
                    throw new UncheckedIOException(exception);
                }

                MediaItem item = newLocalItem(source, title, key, hash, null, null);
                item.publish();
                return mediaItemRepository.saveAndFlush(item);
            });
        } catch (UncheckedIOException exception) {
            IOException cause = exception.getCause();
            cleanupFailedImport(target, cause);
            throw cause;
        } catch (IOException | RuntimeException exception) {
            cleanupFailedImport(target, exception);
            throw exception;
        } finally {
            Files.deleteIfExists(staging);
        }
    }

    private static void moveStagedFile(Path staging, Path target) throws IOException {
        try {
            Files.move(staging, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(staging, target);
        }
    }

    private static void cleanupFailedImport(Path target, Exception failure) {
        try {
            Files.deleteIfExists(target);
        } catch (IOException cleanupFailure) {
            failure.addSuppressed(cleanupFailure);
        }
    }

    PreparedSource inspectPrepared(Path prepared, String relativePath) throws IOException {
        if (relativePath == null) {
            throw new IllegalArgumentException("Expected a source path under video/ or audio/");
        }
        String[] parts = relativePath.split("/", -1);
        if (parts.length != 2 || !(parts[0].equals("video") || parts[0].equals("audio"))) {
            throw new IllegalArgumentException("Expected one filename under video/ or audio/");
        }
        Format format = parts[0].equals("video") ? Format.MP4 : Format.MP3;
        validateFilename(parts[1], format);
        Path folder = prepared.resolve(parts[0]);
        if (!Files.isDirectory(prepared, LinkOption.NOFOLLOW_LINKS)
                || !Files.isDirectory(folder, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Prepared source directory is missing or is a symbolic link");
        }
        Source source = inspect(folder.resolve(parts[1]), format);
        return new PreparedSource(source, fingerprint(source, OutputStream.nullOutputStream()));
    }

    void verifyStored(MediaItem item, PreparedSource prepared) throws IOException {
        Format format = prepared.source().format();
        String key = item.getStorageKey();
        if (item.getSourceType() != MediaSourceType.LOCAL_FILE || item.getMediaType() != format.type
                || key == null || !key.endsWith(format.extension)
                || !STORAGE_UUID.matcher(key.substring(0, key.length() - format.extension.length())).matches()) {
            throw new IllegalArgumentException("Existing recording has an incompatible local storage key or format");
        }
        verifyBytes(mediaDirectory.resolve(key), prepared);
    }

    // The catalog transaction holds the batch write lock. Keeping a verified final file
    // under a stable key lets a retry adopt it even after a process or database failure.
    MediaItem prepareCatalogItem(PreparedSource prepared, String title, long durationMs, String performer)
            throws IOException {
        requireDirectory(mediaDirectory, "Media directory");
        Source source = prepared.source();
        String hash = prepared.sha256();
        String key = UUID.nameUUIDFromBytes(("poetry-app/catalog/" + hash)
                .getBytes(StandardCharsets.US_ASCII)) + source.format().extension;
        Path target = mediaDirectory.resolve(key);
        if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
            verifyBytes(target, prepared);
        } else {
            Path staging = mediaDirectory.resolve(".catalog-" + key + ".part");
            Files.deleteIfExists(staging);
            try {
                String copied = fingerprint(source, Files.newOutputStream(staging, StandardOpenOption.CREATE_NEW,
                        StandardOpenOption.WRITE));
                if (!hash.equals(copied)) {
                    throw new IOException("Source checksum changed during import");
                }
                try (FileChannel channel = FileChannel.open(staging, StandardOpenOption.WRITE)) {
                    channel.force(true);
                }
                Files.move(staging, target, StandardCopyOption.ATOMIC_MOVE);
            } finally {
                Files.deleteIfExists(staging);
            }
        }
        return newLocalItem(source, title, key, hash, durationMs, performer);
    }

    private void verifyBytes(Path stored, PreparedSource prepared) throws IOException {
        Source actual = inspect(stored, prepared.source().format());
        if (actual.size() != prepared.source().size()
                || !fingerprint(actual, OutputStream.nullOutputStream()).equals(prepared.sha256())) {
            throw new IOException("Stored recording bytes do not match the prepared source");
        }
    }

    private MediaItem newLocalItem(Source source, String title, String key, String hash, Long durationMs,
            String performer) {
        String slug = RecordingSlug.allocate(title, performer, mediaItemRepository::existsBySlug);
        return new MediaItem(title, slug, source.format().type, MediaSourceType.LOCAL_FILE, null,
                source.filename(), key, source.format().mimeType, source.size(), hash, durationMs,
                PublicationStatus.PROCESSING, TranscriptStatus.NOT_AVAILABLE);
    }

    private static void validateFilename(String filename, Format format) {
        if (filename == null || filename.isBlank() || filename.length() > 255
                || filename.contains("/") || filename.contains("\\")
                || filename.chars().anyMatch(Character::isISOControl)
                || !filename.toLowerCase(Locale.ROOT).endsWith(format.extension)) {
            throw new IllegalArgumentException("Expected one " + format.extension + " filename, without a path");
        }
    }

    static void validateTitle(String title) {
        if (title == null || title.isBlank() || title.strip().length() > 200
                || title.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Title must have 1 to 200 characters and no control characters");
        }
    }

    private Source inspect(Path path, Format format) throws IOException {
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Source is missing, is not a regular file, or is a symbolic link");
        }
        long size = Files.size(path);
        if (size <= 0 || size > maxFileSizeBytes) {
            throw new IllegalArgumentException("Source size is zero or exceeds configured limit");
        }
        if (format == Format.MP4) {
            validateMp4Header(path);
        } else {
            validateMp3Header(path);
        }
        return new Source(path, path.getFileName().toString(), format, size);
    }

    private static void requireDirectory(Path directory, String description) {
        if (!Files.isDirectory(directory)) {
            throw new IllegalStateException(description + " is not mounted");
        }
    }

    private static void validateMp4Header(Path source) throws IOException {
        try (InputStream input = Files.newInputStream(source, LinkOption.NOFOLLOW_LINKS)) {
            byte[] header = input.readNBytes(12);
            if (header.length < 12 || header[4] != 'f' || header[5] != 't'
                    || header[6] != 'y' || header[7] != 'p') {
                throw new IllegalArgumentException("File does not have an MP4 ftyp header");
            }
        }
    }

    /**
     * Verify a real MPEG Layer III audio frame, optionally following an ID3v2 tag.
     * This is a lightweight format check, not a decoder or full codec validator.
     */
    private static void validateMp3Header(Path source) throws IOException {
        try (InputStream input = Files.newInputStream(source, LinkOption.NOFOLLOW_LINKS)) {
            byte[] first = input.readNBytes(10);
            if (first.length < 4) {
                throw new IllegalArgumentException("File does not have an MP3 frame header");
            }

            byte[] frameHeader = first;
            if (first[0] == 'I' && first[1] == 'D' && first[2] == '3') {
                int version = first[3] & 0xff;
                if (first.length < 10 || version < 2 || version > 4
                        || ((first[6] | first[7] | first[8] | first[9]) & 0x80) != 0) {
                    throw new IllegalArgumentException("Invalid ID3v2 header");
                }
                long tagSize = ((long) first[6] << 21)
                        | ((long) first[7] << 14)
                        | ((long) first[8] << 7)
                        | first[9];
                long footerSize = version == 4 && (first[5] & 0x10) != 0 ? 10 : 0;
                long frameStart = 10 + tagSize + footerSize;
                if (frameStart + 4 > Files.size(source)) {
                    throw new IllegalArgumentException("ID3 tag contains no audio frames");
                }
                input.skipNBytes(tagSize + footerSize);
                frameHeader = input.readNBytes(4);
            }

            if (!isMpegLayerThreeFrame(frameHeader)) {
                throw new IllegalArgumentException("File does not have an MP3 frame header");
            }
        }
    }

    private static boolean isMpegLayerThreeFrame(byte[] header) {
        if (header.length < 4) {
            return false;
        }
        int bits = ((header[0] & 0xff) << 24)
                | ((header[1] & 0xff) << 16)
                | ((header[2] & 0xff) << 8)
                | (header[3] & 0xff);
        int version = (bits >>> 19) & 0x3;
        int layer = (bits >>> 17) & 0x3;
        int bitrate = (bits >>> 12) & 0xf;
        int sampleRate = (bits >>> 10) & 0x3;
        return (bits >>> 21) == 0x7ff
                && version != 1 && layer == 1
                && bitrate > 0 && bitrate < 15
                && sampleRate != 3;
    }

    private String fingerprint(Source source, OutputStream destination) throws IOException {
        MessageDigest digest = sha256();
        long total = 0;
        try (OutputStream output = destination;
             InputStream input = Files.newInputStream(source.path(), LinkOption.NOFOLLOW_LINKS)) {
            byte[] buffer = new byte[BUFFER_SIZE];
            int read;
            while ((read = input.read(buffer)) != -1) {
                total += read;
                if (total > source.size()) {
                    throw new IOException("Source grew while reading");
                }
                digest.update(buffer, 0, read);
                output.write(buffer, 0, read);
            }
        }
        if (total != source.size() || Files.size(source.path()) != source.size()) {
            throw new IOException("Source changed while reading");
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
