package com.poetryapp.backend.catalog.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.poetryapp.backend.catalog.domain.LiteraryWork;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LiteraryWorkRepository extends JpaRepository<LiteraryWork, UUID> {

    Page<LiteraryWork> findAllByPublishedTrue(Pageable pageable);

    Optional<LiteraryWork> findBySlug(String slug);

    List<LiteraryWork> findAllByAuthor_Id(UUID authorId);

    List<LiteraryWork> findAllByRecordings_Id(UUID mediaId);

    boolean existsBySlugAndRecordings_Id(String slug, UUID mediaId);

    Optional<LiteraryWork> findBySlugAndPublishedTrue(String slug);

    @Query("""
            select recording.id as mediaId, work.id as workId, work.slug as slug, work.title as title,
                author.id as authorId, author.displayName as authorName
            from LiteraryWork work
            join work.recordings recording
            join work.author author
            where work.published = true and recording.id in :mediaIds
            order by work.title, work.id
            """)
    List<RecordingWork> findPublishedRecordingWorks(@Param("mediaIds") Collection<UUID> mediaIds);

    interface RecordingWork {
        UUID getMediaId();
        UUID getWorkId();
        String getSlug();
        String getTitle();
        UUID getAuthorId();
        String getAuthorName();
    }
}
