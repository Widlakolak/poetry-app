package com.poetryapp.backend.catalog.repository;

import java.util.Optional;
import java.util.UUID;

import com.poetryapp.backend.catalog.domain.Creator;
import com.poetryapp.backend.catalog.domain.CreatorRole;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CreatorRepository extends JpaRepository<Creator, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select creator from Creator creator where creator.id = :id")
    Optional<Creator> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            select creator from Creator creator
            where exists (
                select credit from MediaCredit credit
                where credit.creator = creator and credit.creditRole = :role
                  and (:role <> ARTIST or credit.mediaItem.publicationStatus = PUBLISHED)
            ) or (:role = POET and exists (
                select work from LiteraryWork work where work.author = creator and work.published = true
            ))
            """)
    Page<Creator> findAllByRole(@Param("role") CreatorRole role, Pageable pageable);

    @Query("""
            select creator from Creator creator
            where not exists (
                select credit from MediaCredit credit
                where credit.creator = creator and credit.creditRole = ARTIST
            ) or exists (
                select credit from MediaCredit credit
                where credit.creator = creator and
                      (credit.creditRole = POET or credit.mediaItem.publicationStatus = PUBLISHED)
            ) or exists (
                select work from LiteraryWork work where work.author = creator and work.published = true
            )
            """)
    Page<Creator> findPublicCreators(Pageable pageable);
}
