package com.poetryapp.backend.catalog.api;

import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.poetryapp.backend.catalog.domain.MediaItem;
import com.poetryapp.backend.catalog.domain.MediaSourceType;
import com.poetryapp.backend.catalog.domain.MediaType;
import com.poetryapp.backend.catalog.domain.TranscriptStatus;

public record MediaItemResponse(
        UUID id,
        String slug,
        String title,
        MediaType mediaType,
        MediaSourceType sourceType,
        String sourceUrl,
        Long durationMs,
        TranscriptStatus transcriptStatus,
        Instant publishedAt,
        @JsonInclude(JsonInclude.Include.NON_NULL) MediaRelationsResponse relations) {

    public static MediaItemResponse from(MediaItem mediaItem) {
        return from(mediaItem, null);
    }

    public static MediaItemResponse from(MediaItem mediaItem, MediaRelationsResponse relations) {
        return new MediaItemResponse(
                mediaItem.getId(),
                mediaItem.getSlug(),
                mediaItem.getTitle(),
                mediaItem.getMediaType(),
                mediaItem.getSourceType(),
                mediaItem.getSourceUrl(),
                mediaItem.getDurationMs(),
                mediaItem.getTranscriptStatus(),
                mediaItem.getPublishedAt(),
                relations);
    }
}
