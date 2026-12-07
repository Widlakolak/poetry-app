package com.poetryapp.backend.media;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.poetryapp.backend.catalog.domain.CreatorRole;
import com.poetryapp.backend.catalog.domain.MediaItem;
import com.poetryapp.backend.catalog.domain.PublicationStatus;
import com.poetryapp.backend.catalog.repository.MediaItemRepository;
import com.poetryapp.backend.media.CatalogImportManifest.Person;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class CatalogArchiveService {

    private final MediaItemRepository media;
    private final CatalogCreatorResolver creators;
    private final CatalogImportLock lock;

    CatalogArchiveService(MediaItemRepository media, CatalogCreatorResolver creators, CatalogImportLock lock) {
        this.media = media;
        this.creators = creators;
        this.lock = lock;
    }

    record Candidate(UUID id, String title, PublicationStatus status, List<String> credits, boolean shared) {}

    record Plan(List<Candidate> candidates, String approval, long archived) {}

    @Transactional(readOnly = true)
    public Plan preview(List<Person> artists) {
        return process(artists, null, false);
    }

    @Transactional
    public Plan archive(List<Person> artists, String approval) {
        lock.acquire();
        return process(artists, approval, true);
    }

    private Plan process(List<Person> artists, String approval, boolean apply) {
        if (artists.isEmpty()) {
            throw new IllegalArgumentException("The archive artist list is empty");
        }
        Set<UUID> targetIds = new LinkedHashSet<>();
        for (Person artist : artists) {
            if (artist.id() == null) {
                throw new IllegalArgumentException("Archive targets require a confirmed creator UUID");
            }
            creators.resolve(artist);
            if (!targetIds.add(artist.id())) {
                throw new IllegalArgumentException("Repeated archive target " + artist.id());
            }
        }

        List<MediaItem> items = media.findCreditedMedia(targetIds, CreatorRole.ARTIST);
        List<Candidate> candidates = items.stream().map(item -> candidate(item, targetIds)).toList();
        String expectedApproval = approvalFor(targetIds, candidates);
        long changed = 0;
        if (apply) {
            if (!expectedApproval.equals(approval)) {
                throw new IllegalArgumentException("Archive approval does not match the current archive preview");
            }
            if (candidates.stream().anyMatch(candidate -> candidate.shared()
                    && candidate.status() == PublicationStatus.PUBLISHED)) {
                throw new IllegalArgumentException("Archive blocked by a published recording with an additional artist");
            }
            for (MediaItem item : items) {
                if (item.getPublicationStatus() == PublicationStatus.PUBLISHED) {
                    item.archive();
                    changed++;
                }
            }
        }
        return new Plan(candidates, expectedApproval, changed);
    }

    private static Candidate candidate(MediaItem item, Set<UUID> targetIds) {
        var credits = item.getCredits();
        List<String> names = credits.stream().map(credit -> credit.getCreditRole() + " "
                + credit.getCreator().getDisplayName() + " [" + credit.getCreator().getId() + "]").sorted().toList();
        boolean shared = credits.stream().anyMatch(credit -> credit.getCreditRole() == CreatorRole.ARTIST
                && !targetIds.contains(credit.getCreator().getId()));
        return new Candidate(item.getId(), item.getTitle(), item.getPublicationStatus(), names, shared);
    }

    private static String approvalFor(Set<UUID> ids, List<Candidate> candidates) {
        try {
            var hash = MessageDigest.getInstance("SHA-256");
            ids.stream().sorted().forEach(id -> addToHash(hash, id.toString()));
            for (Candidate candidate : candidates) {
                addToHash(hash, candidate.id().toString());
                addToHash(hash, candidate.title());
                // A successfully archived row still matches the approved plan on a retry.
                String status = candidate.status() == PublicationStatus.ARCHIVED
                        ? PublicationStatus.PUBLISHED.name() : candidate.status().name();
                addToHash(hash, status);
                candidate.credits().forEach(credit -> addToHash(hash, credit));
            }
            return HexFormat.of().formatHex(hash.digest());
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private static void addToHash(MessageDigest digest, String value) {
        digest.update(value.getBytes(StandardCharsets.UTF_8));
        digest.update((byte) 0);
    }
}
