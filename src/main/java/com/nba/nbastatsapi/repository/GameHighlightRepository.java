package com.nba.nbastatsapi.repository;

import com.nba.nbastatsapi.entity.GameHighlight;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Repository
public interface GameHighlightRepository
        extends JpaRepository<GameHighlight, Long> {

    // Retrieve highlights that require verification
    List<GameHighlight> findByLastVerifiedAtBeforeOrderByLastVerifiedAtAsc(
            Instant cutoff,
            Pageable pageable
    );

    // Remove highlights that have exceeded the verification deadline
    @Transactional
    @Modifying
    @Query("""
        DELETE FROM GameHighlight h
        WHERE h.lastVerifiedAt <= :cutoff
        """)
    int deleteExpiredHighlights(
            @Param("cutoff") Instant cutoff
    );
}