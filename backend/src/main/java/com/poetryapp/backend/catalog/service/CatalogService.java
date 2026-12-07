package com.poetryapp.backend.catalog.service;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import com.poetryapp.backend.catalog.api.CreatorResponse;
import com.poetryapp.backend.catalog.api.MediaItemResponse;
import com.poetryapp.backend.catalog.api.MediaRelationsResponse;
import com.poetryapp.backend.catalog.api.PageResponse;
import com.poetryapp.backend.catalog.domain.Creator;
import com.poetryapp.backend.catalog.domain.CreatorRole;
import com.poetryapp.backend.catalog.domain.MediaItem;
import com.poetryapp.backend.catalog.domain.PublicationStatus;
import com.poetryapp.backend.catalog.repository.CreatorRepository;
import com.poetryapp.backend.catalog.repository.MediaItemRepository;
import com.poetryapp.backend.common.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CatalogService {

    private static final int MAX_PAGE_SIZE = 100;

    private final MediaItemRepository mediaItemRepository;
    private final CreatorRepository creatorRepository;
    private final CreatorPortraitStorage portraitStorage;
    private final MediaRelationsService mediaRelations;

    public CatalogService(
            MediaItemRepository mediaItemRepository,
            CreatorRepository creatorRepository,
            CreatorPortraitStorage portraitStorage,
            MediaRelationsService mediaRelations) {
        this.mediaItemRepository = mediaItemRepository;
        this.creatorRepository = creatorRepository;
        this.portraitStorage = portraitStorage;
        this.mediaRelations = mediaRelations;
    }

    public PageResponse<MediaItemResponse> getPublishedMedia(int page, int size) {
        PageRequest pageRequest = pageRequest(page, size, Sort.by(
                Sort.Order.desc("publishedAt"),
                Sort.Order.asc("title")));

        Page<MediaItemResponse> response = mediaItemRepository
                .findAllByPublicationStatus(PublicationStatus.PUBLISHED, pageRequest)
                .map(MediaItemResponse::from);

        return PageResponse.from(response);
    }

    public byte[] getCreatorPortrait(UUID creatorId) {
        String storageKey = creatorRepository.findById(creatorId)
                .map(Creator::getPortraitStorageKey)
                .orElseThrow(() -> new ResourceNotFoundException("Portrait not found"));
        try {
            return portraitStorage.read(storageKey);
        } catch (IOException exception) {
            throw new ResourceNotFoundException("Portrait not found");
        }
    }

    public MediaItemResponse getPublishedMedia(UUID id) {
        return MediaItemResponse.from(findPublishedMedia(id));
    }

    public MediaItemResponse getPublishedMediaBySlug(String slug) {
        return mediaItemRepository.findBySlugAndPublicationStatus(slug, PublicationStatus.PUBLISHED)
                .map(MediaItemResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Media item not found"));
    }

    public MediaRelationsResponse getPublishedMediaRelations(UUID id) {
        findPublishedMedia(id);
        return mediaRelations.load(List.of(id)).get(id);
    }

    private MediaItem findPublishedMedia(UUID id) {
        return mediaItemRepository.findByIdAndPublicationStatus(id, PublicationStatus.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException("Media item not found"));
    }

    public PageResponse<CreatorResponse> getCreators(CreatorRole role, int page, int size) {
        PageRequest pageRequest = pageRequest(page, size, Sort.by("displayName", "id"));

        Page<CreatorResponse> response = (role == null
                ? creatorRepository.findPublicCreators(pageRequest)
                : creatorRepository.findAllByRole(role, pageRequest))
                .map(CreatorResponse::from);

        return PageResponse.from(response);
    }

    public PageResponse<MediaItemResponse> getPublishedCreatorMedia(
            UUID creatorId, CreatorRole role, int page, int size) {
        if (!creatorRepository.existsById(creatorId)) {
            throw new ResourceNotFoundException("Creator not found");
        }

        PageRequest pageRequest = pageRequest(page, size, Sort.by(
                Sort.Order.desc("publishedAt"),
                Sort.Order.asc("title")));

        Page<MediaItem> recordings = mediaItemRepository.findPublishedMediaCreditedToCreator(
                creatorId, role, PublicationStatus.PUBLISHED, pageRequest);
        var relations = mediaRelations.load(recordings.stream().map(MediaItem::getId).toList());
        return PageResponse.from(recordings.map(media -> MediaItemResponse.from(media, relations.get(media.getId()))));
    }

    private PageRequest pageRequest(int page, int size, Sort sort) {
        if (page < 0) {
            throw new IllegalArgumentException("Page must be greater than or equal to zero");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("Page size must be between 1 and " + MAX_PAGE_SIZE);
        }
        return PageRequest.of(page, size, sort);
    }
}
