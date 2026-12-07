package com.poetryapp.backend.catalog.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "media_item")
public class MediaItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, unique = true, length = RecordingSlug.MAX_LENGTH)
    private String slug;

    @Enumerated(EnumType.STRING)
    @Column(name = "media_type", nullable = false, length = 16)
    private MediaType mediaType;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 20)
    private MediaSourceType sourceType;

    @Column(name = "source_url", length = 2048)
    private String sourceUrl;

    @Column(name = "original_filename", length = 255)
    private String originalFilename;

    @Column(name = "storage_key", length = 512)
    private String storageKey;

    @Column(name = "mime_type", length = 120)
    private String mimeType;

    @Column(name = "file_size_bytes")
    private Long fileSizeBytes;

    @Column(name = "sha256", length = 64)
    private String sha256;

    @Column(name = "duration_ms")
    private Long durationMs;

    @Enumerated(EnumType.STRING)
    @Column(name = "publication_status", nullable = false, length = 20)
    private PublicationStatus publicationStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "transcript_status", nullable = false, length = 20)
    private TranscriptStatus transcriptStatus;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @OneToMany(mappedBy = "mediaItem", cascade = CascadeType.PERSIST)
    private List<MediaCredit> credits = new ArrayList<>();

    protected MediaItem() {
    }

    public MediaItem(
            String title,
            String slug,
            MediaType mediaType,
            MediaSourceType sourceType,
            String sourceUrl,
            String originalFilename,
            String storageKey,
            String mimeType,
            Long fileSizeBytes,
            String sha256,
            Long durationMs,
            PublicationStatus publicationStatus,
            TranscriptStatus transcriptStatus) {
        if (!RecordingSlug.isValid(slug)) {
            throw new IllegalArgumentException("Invalid recording slug");
        }
        this.title = title;
        this.slug = slug;
        this.mediaType = mediaType;
        this.sourceType = sourceType;
        this.sourceUrl = sourceUrl;
        this.originalFilename = originalFilename;
        this.storageKey = storageKey;
        this.mimeType = mimeType;
        this.fileSizeBytes = fileSizeBytes;
        this.sha256 = sha256;
        this.durationMs = durationMs;
        this.publicationStatus = publicationStatus;
        this.transcriptStatus = transcriptStatus;
    }

    @PrePersist
    void prePersist() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public UUID getId() { return id; }
    public String getSlug() { return slug; }
    public String getTitle() { return title; }
    public MediaType getMediaType() { return mediaType; }
    public MediaSourceType getSourceType() { return sourceType; }
    public String getSourceUrl() { return sourceUrl; }
    public String getOriginalFilename() { return originalFilename; }
    public String getSha256() { return sha256; }
    public Long getFileSizeBytes() { return fileSizeBytes; }
    public List<MediaCredit> getCredits() { return List.copyOf(credits); }
    public Long getDurationMs() { return durationMs; }
    public PublicationStatus getPublicationStatus() { return publicationStatus; }
    public String getStorageKey() { return storageKey; }
    public TranscriptStatus getTranscriptStatus() { return transcriptStatus; }
    public Instant getPublishedAt() { return publishedAt; }

    public void addCredit(Creator creator, CreatorRole role) {
        credits.add(new MediaCredit(this, creator, role));
    }

    public void completeLocalMetadata(String checksum, long size, long duration) {
        if (sha256 == null) {
            sha256 = checksum;
        }
        if (fileSizeBytes == null) {
            fileSizeBytes = size;
        }
        if (durationMs == null) {
            durationMs = duration;
        }
    }

    public void archive() {
        if (publicationStatus == PublicationStatus.PUBLISHED) {
            publicationStatus = PublicationStatus.ARCHIVED;
        }
    }

    public void publish() {
        this.publicationStatus = PublicationStatus.PUBLISHED;
        this.publishedAt = Instant.now();
    }
}
