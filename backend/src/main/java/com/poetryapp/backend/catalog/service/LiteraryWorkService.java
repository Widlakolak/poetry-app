package com.poetryapp.backend.catalog.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.poetryapp.backend.catalog.api.LiteraryWorkResponse;
import com.poetryapp.backend.catalog.api.MediaRelationsResponse;
import com.poetryapp.backend.catalog.api.PageResponse;
import com.poetryapp.backend.catalog.domain.LiteraryWork;
import com.poetryapp.backend.catalog.domain.MediaItem;
import com.poetryapp.backend.catalog.domain.PublicationStatus;
import com.poetryapp.backend.catalog.repository.LiteraryWorkRepository;
import com.poetryapp.backend.common.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class LiteraryWorkService {

    private static final int MAX_PAGE_SIZE = 100;

    private final LiteraryWorkRepository repository;
    private final MediaRelationsService mediaRelations;

    public LiteraryWorkService(LiteraryWorkRepository repository, MediaRelationsService mediaRelations) {
        this.repository = repository;
        this.mediaRelations = mediaRelations;
    }

    public PageResponse<LiteraryWorkResponse> publishedWorks(int page, int size) {
        if (page < 0) {
            throw new IllegalArgumentException("Page must be greater than or equal to zero");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("Page size must be between 1 and " + MAX_PAGE_SIZE);
        }

        Page<LiteraryWork> works = repository.findAllByPublishedTrue(
                PageRequest.of(page, size, Sort.by("title", "id")));
        var relations = loadRelations(works.getContent());
        return PageResponse.from(works.map(work -> LiteraryWorkResponse.from(work, relations)));
    }

    public LiteraryWorkResponse publishedWork(String slug) {
        LiteraryWork work = repository.findBySlugAndPublishedTrue(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Literary work not found"));
        return LiteraryWorkResponse.from(work, loadRelations(List.of(work)));
    }

    private Map<UUID, MediaRelationsResponse> loadRelations(List<LiteraryWork> works) {
        return mediaRelations.load(works.stream().flatMap(work -> work.getRecordings().stream())
                .filter(media -> media.getPublicationStatus() == PublicationStatus.PUBLISHED)
                .map(MediaItem::getId).distinct().toList());
    }
}
