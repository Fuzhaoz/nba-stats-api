package com.nba.nbastatsapi.repository;

import com.nba.nbastatsapi.entity.Player;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;

@Repository
public interface PlayerRepository extends JpaRepository<Player, Long> {
    Optional<Player> findByPlayerIdFromApi(Integer playerIdFromApi);
    List<Player> findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(
            String firstName, String lastName);
    List<Player> findByIsActiveTrue();
    List<Player> findByTeam_IdAndIsActiveTrue(Long teamId);
    @Query("""
        SELECT p FROM Player p
        WHERE p.isActive = true
        AND LOWER(CONCAT(p.firstName, ' ', p.lastName))
            LIKE LOWER(CONCAT('%', :name, '%'))
        ORDER BY p.firstName ASC, p.lastName ASC, p.id ASC
        """)
    List<Player> searchActivePlayersByName(
            @Param("name") String name,
            Pageable pageable
    );
    @Query("""
    SELECT p FROM Player p
    LEFT JOIN p.team t
    WHERE p.isActive = true
    AND (:teamId IS NULL OR t.id = :teamId)
    AND (
        CAST(:position AS string) IS NULL
        OR p.position LIKE CONCAT('%', CAST(:position AS string), '%')
    )
    ORDER BY p.firstName ASC, p.lastName ASC, p.id ASC
    """)
    Page<Player> findActivePlayers(
            @Param("teamId") Long teamId,
            @Param("position") String position,
            Pageable pageable
    );
}
