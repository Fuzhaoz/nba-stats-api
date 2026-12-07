package com.nba.nbastatsapi.repository;

import com.nba.nbastatsapi.entity.FavoritePlayer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FavoritePlayerRepository
        extends JpaRepository<FavoritePlayer, Long> {

    // Find all favorite players of a user
    List<FavoritePlayer> findByUser_IdOrderByCreatedAtDesc(
            Long userId
    );

    // Check whether the user has already saved the player
    boolean existsByUser_IdAndPlayer_Id(
            Long userId,
            Long playerId
    );

    // Remove a specific favorite player
    void deleteByUser_IdAndPlayer_Id(
            Long userId,
            Long playerId
    );
}