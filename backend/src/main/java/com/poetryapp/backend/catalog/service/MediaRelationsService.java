package com.poetryapp.backend.catalog.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import com.poetryapp.backend.catalog.api.MediaRelationsResponse;
import com.poetryapp.backend.catalog.api.MediaRelationsResponse.CreatorLink;
import com.poetryapp.backend.catalog.api.MediaRelationsResponse.WorkLink;
import com.poetryapp.backend.catalog.domain.CreatorRole;
import com.poetryapp.backend.catalog.repository.LiteraryWorkRepository;
import com.poetryapp.backend.catalog.repository.LiteraryWorkRepository.RecordingWork;
import com.poetryapp.backend.catalog.repository.MediaItemRepository;
import com.poetryapp.backend.catalog.repository.MediaItemRepository.RecordingCredit;
import org.springframework.stereotype.Service;

@Service
class MediaRelationsService {

    private final MediaItemRepository media;
    private final LiteraryWorkRepository works;

    MediaRelationsService(MediaItemRepository media, LiteraryWorkRepository works) {
        this.media = media;
        this.works = works;
    }

    Map<UUID, MediaRelationsResponse> load(Collection<UUID> publishedMediaIds) {
        if (publishedMediaIds.isEmpty()) {
            return Map.of();
        }

        var creditsByMedia = media.findRecordingCredits(publishedMediaIds).stream()
                .collect(Collectors.groupingBy(RecordingCredit::getMediaId));
        var worksByMedia = works.findPublishedRecordingWorks(publishedMediaIds).stream()
                .collect(Collectors.groupingBy(RecordingWork::getMediaId));

        return publishedMediaIds.stream().collect(Collectors.toMap(id -> id, id -> links(
                creditsByMedia.getOrDefault(id, List.of()), worksByMedia.getOrDefault(id, List.of()))));
    }

    private MediaRelationsResponse links(List<RecordingCredit> credits, List<RecordingWork> works) {
        Map<UUID, CreatorLink> authors = new LinkedHashMap<>();
        List<CreatorLink> performers = new ArrayList<>();
        List<WorkLink> relatedWorks = new ArrayList<>();
        for (RecordingWork work : works) {
            authors.putIfAbsent(work.getAuthorId(), new CreatorLink(work.getAuthorId(), work.getAuthorName()));
            relatedWorks.add(new WorkLink(work.getWorkId(), work.getSlug(), work.getTitle()));
        }
        for (RecordingCredit credit : credits) {
            CreatorLink creator = new CreatorLink(credit.getCreatorId(), credit.getDisplayName());
            if (credit.getRole() == CreatorRole.POET) {
                authors.putIfAbsent(creator.id(), creator);
            } else if (credit.getRole() == CreatorRole.ARTIST) {
                performers.add(creator);
            }
        }
        return new MediaRelationsResponse(List.copyOf(authors.values()), performers, relatedWorks);
    }
}
