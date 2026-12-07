package com.poetryapp.backend.catalog.repository;

import java.util.List;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

import com.poetryapp.backend.catalog.domain.CreatorRole;
import com.poetryapp.backend.catalog.domain.MediaItem;
import com.poetryapp.backend.catalog.domain.PublicationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MediaItemRepository extends JpaRepository<MediaItem, UUID> {

    Page<MediaItem> findAllByPublicationStatus(PublicationStatus status, Pageable pageable);

    Optional<MediaItem> findByIdAndPublicationStatus(UUID id, PublicationStatus status);

    Optional<MediaItem> findBySlugAndPublicationStatus(String slug, PublicationStatus status);

    boolean existsBySlug(String slug);

    @Query(
            value = """
                    select distinct item
                    from MediaItem item
                    join item.credits credit
                    where credit.creator.id = :creatorId
                      and credit.creditRole = :role
                      and item.publicationStatus = :status
                    """,
            countQuery = """
                    select count(distinct item.id)
                    from MediaItem item
                    join item.credits credit
                    where credit.creator.id = :creatorId
                      and credit.creditRole = :role
                      and item.publicationStatus = :status
                    """)
    Page<MediaItem> findPublishedMediaCreditedToCreator(
            @Param("creatorId") UUID creatorId,
            @Param("role") CreatorRole role,
            @Param("status") PublicationStatus status,
            Pageable pageable);

    @Query("""
            select item from MediaItem item
            where exists (select credit from MediaCredit credit
                          where credit.mediaItem = item and credit.creditRole = :role
                            and credit.creator.id in :creatorIds)
            order by item.id
            """)
    List<MediaItem> findCreditedMedia(
            @Param("creatorIds") Collection<UUID> creatorIds, @Param("role") CreatorRole role);

    @Query("""
            select item.id as mediaId, creator.id as creatorId,
                creator.displayName as displayName, credit.creditRole as role
            from MediaCredit credit
            join credit.mediaItem item
            join credit.creator creator
            where item.id in :mediaIds
            order by creator.displayName, creator.id
            """)
    List<RecordingCredit> findRecordingCredits(@Param("mediaIds") Collection<UUID> mediaIds);

    interface RecordingCredit {
        UUID getMediaId();
        UUID getCreatorId();
        String getDisplayName();
        CreatorRole getRole();
    }

    Optional<MediaItem> findBySha256(String sha256);
}
