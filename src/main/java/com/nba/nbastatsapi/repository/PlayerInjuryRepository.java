package com.nba.nbastatsapi.repository;

import com.nba.nbastatsapi.entity.PlayerInjury;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlayerInjuryRepository
        extends JpaRepository<PlayerInjury, Long> {

    Optional<PlayerInjury> findByPlayer_Id(Long playerId);

    List<PlayerInjury> findByPlayer_Team_Id(Long teamId);
}