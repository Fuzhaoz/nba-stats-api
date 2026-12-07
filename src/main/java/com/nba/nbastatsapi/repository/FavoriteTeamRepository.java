package com.nba.nbastatsapi.repository;

import com.nba.nbastatsapi.entity.FavoriteTeam;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FavoriteTeamRepository
        extends JpaRepository<FavoriteTeam, Long> {

    // Find all favorite teams of a user
    List<FavoriteTeam> findByUser_IdOrderByCreatedAtDesc(
            Long userId
    );

    // Check whether the user has already saved the team
    boolean existsByUser_IdAndTeam_Id(
            Long userId,
            Long teamId
    );

    // Remove a specific favorite team
    void deleteByUser_IdAndTeam_Id(
            Long userId,
            Long teamId
    );
}