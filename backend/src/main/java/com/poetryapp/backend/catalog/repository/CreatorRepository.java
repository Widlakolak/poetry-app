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

    @Query(
            value = """
                    select distinct creator
                    from Creator creator
                    join creator.credits credit
                    where credit.creditRole = :role
                    order by creator.displayName
                    """,
            countQuery = """
                    select count(distinct creator.id)
                    from Creator creator
                    join creator.credits credit
                    where credit.creditRole = :role
                    """)
    Page<Creator> findAllByRole(@Param("role") CreatorRole role, Pageable pageable);
}
