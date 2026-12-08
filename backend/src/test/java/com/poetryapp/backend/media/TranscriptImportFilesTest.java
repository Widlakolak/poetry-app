package com.poetryapp.backend.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;

import com.poetryapp.backend.media.TranscriptImportFiles.AccessMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class TranscriptImportFilesTest {

    private static final String MANIFEST = "metadata/test.json";
    private static final String SOURCE = "transcripts/nested/próbka.TXT";

    @TempDir Path temp;
    private Path prepared;

    @BeforeEach
    void prepare() throws IOException {
        prepared = Files.createDirectory(temp.resolve("prepared"));
        Files.createDirectory(prepared.resolve("metadata"));
        Files.createDirectories(prepared.resolve("transcripts/nested"));
    }

    @ParameterizedTest
    @EnumSource(AccessMode.class)
    void readsManifestAndKeepsOriginalTranscript(AccessMode mode) throws Exception {
        byte[] manifest = "{\"version\":1,\"tracks\":[]}\n".getBytes(StandardCharsets.UTF_8);
        String text = "  Próbny wers.\r\n\r\nDruga linia.  \r\n";
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        Files.write(prepared.resolve(MANIFEST), manifest);
        Files.write(prepared.resolve(SOURCE), bytes);

        var files = new TranscriptImportFiles(prepared, mode);
        assertThat(files.readManifest(MANIFEST)).isEqualTo(manifest);
        var transcript = files.readText(SOURCE, sha256(bytes));
        assertThat(transcript.fullText()).isEqualTo(text);
        assertThat(transcript.lines()).containsExactly("  Próbny wers.", "Druga linia.  ");
    }

    @ParameterizedTest
    @EnumSource(AccessMode.class)
    void distinguishesMissingFileAndMissingDirectory(AccessMode mode) {
        var files = new TranscriptImportFiles(prepared, mode);
        assertThatThrownBy(() -> files.readManifest(MANIFEST))
                .isInstanceOf(IOException.class).hasMessageContaining("NOT_FOUND", "metadata/test.json")
                .hasCauseInstanceOf(NoSuchFileException.class);
        assertThatThrownBy(() -> files.readManifest("metadata/absent/test.json"))
                .isInstanceOf(IOException.class).hasMessageContaining("NOT_FOUND", "metadata/absent")
                .hasCauseInstanceOf(NoSuchFileException.class);
    }

    @ParameterizedTest
    @EnumSource(AccessMode.class)
    void distinguishesPermissionErrors(AccessMode mode) throws Exception {
        Path denied = Files.writeString(prepared.resolve(MANIFEST), "SYNTHETIC_PRIVATE_INPUT");
        Files.setPosixFilePermissions(denied, Set.of());
        assumeFalse(Files.isReadable(denied), "The test needs a user without privileges to bypass file permissions");

        var files = new TranscriptImportFiles(prepared, mode);
        assertThatThrownBy(() -> files.readManifest(MANIFEST))
                .isInstanceOf(IOException.class).hasMessageContaining("ACCESS_DENIED", "metadata/test.json")
                .hasMessageNotContaining("SYNTHETIC_PRIVATE_INPUT").hasCauseInstanceOf(AccessDeniedException.class);
    }

    @ParameterizedTest
    @EnumSource(AccessMode.class)
    void rejectsSymlinksInFilesDirectoriesAndPreparedPath(AccessMode mode) throws Exception {
        Path external = Files.writeString(temp.resolve("outside.json"), "{}");
        Files.createSymbolicLink(prepared.resolve(MANIFEST), external);
        Files.createSymbolicLink(prepared.resolve("metadata/link"), temp);
        Path linkedPrepared = Files.createSymbolicLink(temp.resolve("linked-prepared"), prepared);

        var files = new TranscriptImportFiles(prepared, mode);
        assertThatThrownBy(() -> files.readManifest(MANIFEST))
                .isInstanceOf(IOException.class).hasMessageContaining("SYMBOLIC_LINK", "metadata/test.json");
        assertThatThrownBy(() -> files.readManifest("metadata/link/outside.json"))
                .isInstanceOf(IOException.class).hasMessageContaining("SYMBOLIC_LINK", "metadata/link");
        assertThatThrownBy(() -> new TranscriptImportFiles(linkedPrepared, mode).readManifest(MANIFEST))
                .isInstanceOf(IOException.class).hasMessageContaining("SYMBOLIC_LINK", "linked-prepared");
    }

    @ParameterizedTest
    @EnumSource(AccessMode.class)
    void rejectsTraversalAbsolutePathsAndFilesInOtherFolders(AccessMode mode) throws Exception {
        Path external = Files.writeString(temp.resolve("outside.json"), "{}");
        Files.writeString(prepared.resolve("transcripts/outside.json"), "{}");
        var files = new TranscriptImportFiles(prepared, mode);
        for (String invalid : Set.of(external.toString(), "metadata/../../outside.json",
                "metadata/../transcripts/outside.json", "transcripts/outside.json")) {
            assertThatThrownBy(() -> files.readManifest(invalid))
                    .isInstanceOf(IOException.class).hasMessageContaining("Expected a relative .json file under metadata/");
        }
    }

    @ParameterizedTest
    @EnumSource(AccessMode.class)
    void rejectsWrongFileTypesAndOversizeInputs(AccessMode mode) throws Exception {
        Files.createDirectory(prepared.resolve(MANIFEST));
        Files.writeString(prepared.resolve("metadata/large.json"), "x".repeat(256 * 1024 + 1));
        Files.writeString(prepared.resolve("metadata/plain"), "{}");
        var files = new TranscriptImportFiles(prepared, mode);
        assertThatThrownBy(() -> files.readManifest(MANIFEST))
                .isInstanceOf(IOException.class).hasMessageContaining("NOT_REGULAR_FILE");
        assertThatThrownBy(() -> files.readManifest("metadata/plain/test.json"))
                .isInstanceOf(IOException.class).hasMessageContaining("NOT_DIRECTORY");
        assertThatThrownBy(() -> files.readManifest("metadata/large.json"))
                .isInstanceOf(IOException.class).hasMessageContaining("File exceeds 256 KiB");
    }

    @ParameterizedTest
    @EnumSource(AccessMode.class)
    void verifiesHashAndUtf8AfterReading(AccessMode mode) throws Exception {
        byte[] invalidUtf8 = {(byte) 0xc3, 0x28};
        Files.write(prepared.resolve(SOURCE), invalidUtf8);
        var files = new TranscriptImportFiles(prepared, mode);
        assertThatThrownBy(() -> files.readText(SOURCE, "0".repeat(64)))
                .isInstanceOf(IOException.class).hasMessage("SHA-256 mismatch");
        assertThatThrownBy(() -> files.readText(SOURCE, sha256(invalidUtf8)))
                .isInstanceOf(IOException.class).hasMessage("Invalid UTF-8");
    }

    @Test
    void reportsProviderWithoutSecureDirectoryStreamWithoutFallingBack() throws Exception {
        try (var zip = FileSystems.newFileSystem(temp.resolve("fixture.zip"), Map.of("create", "true"))) {
            var root = zip.getPath("/prepared");
            Files.createDirectories(root.resolve("metadata"));
            Files.writeString(root.resolve(MANIFEST), "{}");
            assertThat(Files.readString(root.resolve(MANIFEST))).isEqualTo("{}");

            var files = new TranscriptImportFiles(root, AccessMode.SECURE);
            assertThatThrownBy(() -> files.readManifest(MANIFEST))
                    .isInstanceOf(IOException.class)
                    .hasMessageContaining("UNSUPPORTED_OPERATION", "secure", "opening the filesystem root",
                            "SecureDirectoryStream is unavailable")
                    .hasCauseInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Test
    void rejectsUnknownAccessMode() {
        assertThatThrownBy(() -> AccessMode.fromProperty("auto"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("secure or compatible");
    }

    private static String sha256(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
}
