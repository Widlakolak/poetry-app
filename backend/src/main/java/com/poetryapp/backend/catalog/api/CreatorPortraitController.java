package com.poetryapp.backend.catalog.api;

import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.UUID;
import java.util.regex.Pattern;

import com.poetryapp.backend.catalog.repository.CreatorRepository;
import com.poetryapp.backend.common.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CreatorPortraitController {

    private static final Pattern PORTRAIT_KEY =
            Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)*\\.webp");
    private final CreatorRepository creators;
    private final Path portraitDirectory;

    public CreatorPortraitController(CreatorRepository creators,
            @Value("${app.media.storage-dir:/data/media}") String mediaDirectory) {
        this.creators = creators;
        this.portraitDirectory = Path.of(mediaDirectory).toAbsolutePath().normalize().resolve("portraits");
    }

    @GetMapping("/api/v1/creators/{id}/portrait")
    public ResponseEntity<Resource> portrait(@PathVariable UUID id) {
        String key = creators.findById(id)
                .map(creator -> creator.getPortraitKey())
                .orElseThrow(CreatorPortraitController::notFound);

        if (!PORTRAIT_KEY.matcher(key).matches()) {
            throw notFound();
        }

        Path file = portraitDirectory.resolve(key).normalize();
        if (!file.getParent().equals(portraitDirectory)
                || !Files.isDirectory(portraitDirectory, LinkOption.NOFOLLOW_LINKS)
                || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)
                || !Files.isReadable(file)) {
            throw notFound();
        }

        return ResponseEntity.ok()
                .contentType(MediaType.valueOf("image/webp"))
                .cacheControl(CacheControl.noCache())
                .header("X-Content-Type-Options", "nosniff")
                .body(new FileSystemResource(file));
    }

    private static ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("Creator portrait not found");
    }
}
