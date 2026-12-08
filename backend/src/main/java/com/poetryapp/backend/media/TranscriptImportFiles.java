package com.poetryapp.backend.media;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.SecureDirectoryStream;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributeView;
import java.nio.file.attribute.BasicFileAttributes;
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
    private final AccessMode accessMode;

    TranscriptImportFiles(Path prepared, AccessMode accessMode) {
        this.prepared = prepared.toAbsolutePath().normalize();
        this.accessMode = accessMode;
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
        Path path = prepared.getFileSystem().getPath(name);
        if (!path.startsWith(folder) || path.getNameCount() < 2 || path.getNameCount() > 16
                || !path.equals(path.normalize()) || !name.equals(path.toString())
                || !path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(extension)) {
            throw new IOException("Expected a relative " + extension + " file under " + folder + "/");
        }

        Path target = prepared.resolve(path).normalize();
        if (!target.startsWith(prepared)) {
            throw new IOException("File path is outside the prepared directory");
        }
        byte[] bytes = switch (accessMode) {
            case SECURE -> readSecure(target);
            case COMPATIBLE -> readCompatible(target);
        };
        if (bytes.length > MAX_BYTES) {
            throw new IOException("File exceeds 256 KiB");
        }
        return bytes;
    }

    private byte[] readSecure(Path target) throws IOException {
        Path root = target.getRoot();
        try (var directory = Files.newDirectoryStream(root)) {
            if (!(directory instanceof SecureDirectoryStream<Path> secureDirectory)) {
                throw new UnsupportedOperationException("SecureDirectoryStream is unavailable");
            }
            return readRelative(secureDirectory, root, root.relativize(target));
        } catch (IOException | UnsupportedOperationException | SecurityException exception) {
            throw diagnose(root, "opening the filesystem root", exception);
        }
    }

    private byte[] readRelative(SecureDirectoryStream<Path> directory, Path parent, Path path) throws IOException {
        Path first = path.getName(0);
        Path component = parent.resolve(first);
        boolean file = path.getNameCount() == 1;
        try {
            var view = directory.getFileAttributeView(first, BasicFileAttributeView.class, LinkOption.NOFOLLOW_LINKS);
            if (view == null) {
                throw new UnsupportedOperationException("Descriptor-relative file attributes are unavailable");
            }
            checkComponent(component, view.readAttributes(), file);
            if (!file) {
                try (var child = directory.newDirectoryStream(first, LinkOption.NOFOLLOW_LINKS)) {
                    return readRelative(child, component, path.subpath(1, path.getNameCount()));
                }
            }
            try (var channel = directory.newByteChannel(first, Set.of(StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS));
                    var input = Channels.newInputStream(channel)) {
                return input.readNBytes(MAX_BYTES + 1);
            }
        } catch (IOException | UnsupportedOperationException | SecurityException exception) {
            throw diagnose(component, file ? "reading the file" : "opening a directory by descriptor", exception);
        }
    }

    private byte[] readCompatible(Path target) throws IOException {
        // The operator keeps the read-only prepared mount stable on the host for the entire import.
        Path component = target.getRoot();
        for (Path name : target) {
            component = component.resolve(name);
            try {
                var attributes = Files.readAttributes(component, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
                checkComponent(component, attributes, component.equals(target));
            } catch (IOException | UnsupportedOperationException | SecurityException exception) {
                throw diagnose(component, "checking a path component", exception);
            }
        }
        try (var input = Files.newInputStream(target, LinkOption.NOFOLLOW_LINKS)) {
            return input.readNBytes(MAX_BYTES + 1);
        } catch (IOException | UnsupportedOperationException | SecurityException exception) {
            throw diagnose(target, "reading the file", exception);
        }
    }

    private void checkComponent(Path component, BasicFileAttributes attributes, boolean file) throws ReadFailure {
        if (attributes.isSymbolicLink()) {
            throw failure("SYMBOLIC_LINK", component, "checking a path component", null);
        }
        if (file && !attributes.isRegularFile()) {
            throw failure("NOT_REGULAR_FILE", component, "checking a path component", null);
        }
        if (!file && !attributes.isDirectory()) {
            throw failure("NOT_DIRECTORY", component, "checking a path component", null);
        }
    }

    private ReadFailure diagnose(Path path, String operation, Exception exception) {
        if (exception instanceof ReadFailure failure) {
            return failure;
        }
        String nativeReason = exception instanceof FileSystemException fileError ? fileError.getReason() : null;
        String category = switch (exception) {
            case NoSuchFileException ignored -> "NOT_FOUND";
            case AccessDeniedException ignored -> "ACCESS_DENIED";
            case SecurityException ignored -> "ACCESS_DENIED";
            case UnsupportedOperationException ignored -> "UNSUPPORTED_OPERATION";
            default -> switch (nativeReason == null ? "" : nativeReason.toLowerCase(Locale.ROOT)) {
                case "operation not supported", "function not implemented" -> "UNSUPPORTED_OPERATION";
                default -> "IO_ERROR";
            };
        };
        return failure(category, path, operation, exception);
    }

    private ReadFailure failure(String category, Path path, String operation, Exception cause) {
        String detail = cause instanceof FileSystemException fileError ? fileError.getReason()
                : cause == null ? null : cause.getMessage();
        return new ReadFailure(category + " (" + accessMode.name().toLowerCase(Locale.ROOT) + ", "
                + operation + "): " + path + (detail == null ? "" : " - " + detail), cause);
    }

    private static final class ReadFailure extends IOException {
        ReadFailure(String message, Exception cause) {
            super(message, cause);
        }
    }

    enum AccessMode {
        SECURE, COMPATIBLE;

        static AccessMode fromProperty(String value) {
            return switch (value) {
                case "secure" -> SECURE;
                case "compatible" -> COMPATIBLE;
                default -> throw new IllegalArgumentException("app.transcripts.file-access must be secure or compatible");
            };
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
