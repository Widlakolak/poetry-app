package com.poetryapp.backend.catalog.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.poetryapp.backend.catalog.domain.LiteraryWork;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiteraryWorkRepository extends JpaRepository<LiteraryWork, UUID> {

    Page<LiteraryWork> findAllByPublishedTrue(Pageable pageable);

    Optional<LiteraryWork> findBySlug(String slug);

    List<LiteraryWork> findAllByAuthor_Id(UUID authorId);

    List<LiteraryWork> findAllByRecordings_Id(UUID mediaId);

    Optional<LiteraryWork> findBySlugAndPublishedTrue(String slug);
}
