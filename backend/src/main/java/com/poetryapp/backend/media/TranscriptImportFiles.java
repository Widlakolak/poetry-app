package com.poetryapp.backend.media;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SecureDirectoryStream;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributeView;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Set;

final class TranscriptImportFiles {

    private static final int MAX_BYTES = 256 * 1024;
    private static final int MAX_SEGMENTS = 10_000;

    private final Path prepared;

    TranscriptImportFiles(Path prepared) {
        this.prepared = prepared.toAbsolutePath().normalize();
    }

    byte[] readManifest(String name) throws IOException {
        return read(name, "metadata", ".json");
    }

    Text readText(String source, String sha256) throws IOException {
        byte[] bytes = read(source, "transcripts", ".txt");
        if (!checksum(bytes).equalsIgnoreCase(sha256)) {
            throw new IOException("SHA-256 mismatch");
        }

        String fullText;
        try {
            fullText = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException exception) {
            throw new IOException("Invalid UTF-8");
        }
        if (fullText.indexOf(0) >= 0) {
            throw new IOException("Text contains a NUL character");
        }
        List<String> lines = fullText.lines()
                .filter(line -> line.codePoints().anyMatch(character -> character != 0xfeff
                        && !Character.isWhitespace(character) && !Character.isSpaceChar(character)))
                .limit(MAX_SEGMENTS + 1L)
                .toList();
        if (lines.isEmpty()) {
            throw new IOException("Text is empty");
        }
        if (lines.size() > MAX_SEGMENTS) {
            throw new IOException("Text exceeds 10000 segments");
        }
        return new Text(fullText, lines);
    }

    private byte[] read(String name, String folder, String extension) throws IOException {
        if (name.length() > 1024 || name.indexOf('\\') >= 0 || name.codePoints().anyMatch(Character::isISOControl)
                || !StandardCharsets.UTF_8.newEncoder().canEncode(name)) {
            throw new IOException("Invalid relative file path");
        }
        Path path = Path.of(name);
        if (!path.startsWith(folder) || path.getNameCount() < 2 || path.getNameCount() > 16
                || !path.equals(path.normalize()) || !name.equals(path.toString())
                || !path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(extension)) {
            throw new IOException("Expected a relative " + extension + " file under " + folder + "/");
        }

        byte[] bytes;
        Path root = prepared.getRoot();
        try (var directory = Files.newDirectoryStream(root)) {
            if (!(directory instanceof SecureDirectoryStream<Path> secureDirectory)) {
                throw new IOException();
            }
            bytes = readRelative(secureDirectory, root.relativize(prepared).resolve(path));
        } catch (IOException exception) {
            throw new IOException("Cannot read file: check that it exists, is regular and has no symbolic links");
        }
        if (bytes.length > MAX_BYTES) {
            throw new IOException("File exceeds 256 KiB");
        }
        return bytes;
    }

    private static byte[] readRelative(SecureDirectoryStream<Path> directory, Path path) throws IOException {
        Path first = path.getName(0);
        // Resolve each component relative to an open directory, without following symbolic links.
        if (path.getNameCount() > 1) {
            try (var child = directory.newDirectoryStream(first, LinkOption.NOFOLLOW_LINKS)) {
                return readRelative(child, path.subpath(1, path.getNameCount()));
            }
        }
        var attributes = directory.getFileAttributeView(first, BasicFileAttributeView.class, LinkOption.NOFOLLOW_LINKS);
        if (!attributes.readAttributes().isRegularFile()) {
            throw new IOException();
        }
        try (var channel = directory.newByteChannel(first, Set.of(StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS));
                var input = Channels.newInputStream(channel)) {
            return input.readNBytes(MAX_BYTES + 1);
        }
    }

    private static String checksum(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    record Text(String fullText, List<String> lines) {
        int characters() {
            return fullText.codePointCount(0, fullText.length());
        }
    }
}
