package com.nba.nbastatsapi.repository;

import com.nba.nbastatsapi.entity.Team;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TeamRepository extends JpaRepository<Team, Long> {
    Optional<Team> findByTeamIdFromApi(Integer teamIdFromApi);

    List<Team> findByConferenceIn(List<String> conferences);

}
