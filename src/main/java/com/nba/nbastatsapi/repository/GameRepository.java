package com.nba.nbastatsapi.repository;

import com.nba.nbastatsapi.entity.Game;
import com.nba.nbastatsapi.entity.Player;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GameRepository extends JpaRepository<Game, Long> {
    Optional<Game> findByGameIdFromApi(Integer gameIdFromApi);
    List<Game> findByDate(String date);
    List<Game> findBySeason(Integer season);
    List<Game> findByHomeTeamIdOrVisitorTeamId(Long homeTeamId, Long visitorTeamId);
    List<Game> findByHomeTeamId(Long homeTeamId);
    List<Game> findByVisitorTeamId(Long visitorTeamId);
    @Query("SELECT g FROM Game g WHERE (g.homeTeam.id = :teamId OR g.visitorTeam.id = :teamId) AND g.status = 'Final' ORDER BY g.date DESC LIMIT :limit")
    List<Game> findRecentGamesByTeamId(@Param("teamId") Long teamId, @Param("limit") int limit);
    List<Game> findBySeasonOrderByDateAscIdAsc(Integer season);

    @Query("""
    SELECT g FROM Game g
    WHERE (g.homeTeam.id = :teamId OR g.visitorTeam.id = :teamId)
      AND g.status = 'Final'
      AND g.date < :gameDate
    ORDER BY g.date DESC, g.id DESC
    LIMIT 5
    """)
    List<Game> findLast5GamesBeforeDate(
            @Param("teamId") Long teamId,
            @Param("gameDate") String gameDate
    );


    @Query("""
    SELECT g FROM Game g
    WHERE g.season = :season
      AND g.status = 'Final'
      AND g.date < :gameDate
      AND (
          (g.homeTeam.id = :teamAId AND g.visitorTeam.id = :teamBId)
          OR
          (g.homeTeam.id = :teamBId AND g.visitorTeam.id = :teamAId)
      )
    ORDER BY g.date DESC
    """)
    List<Game> findHeadToHeadGamesBeforeDate(
            @Param("teamAId") Long teamAId,
            @Param("teamBId") Long teamBId,
            @Param("season") Integer season,
            @Param("gameDate") String gameDate
    );

    @Query("""
    SELECT g FROM Game g
    WHERE g.season = :season
      AND (g.homeTeam.id = :teamId OR g.visitorTeam.id = :teamId)
    ORDER BY g.date ASC, g.id ASC
    """)
    List<Game> findTeamGamesBySeason(
            @Param("teamId") Long teamId,
            @Param("season") Integer season
    );

    @Query(value = """
    SELECT g.*
    FROM games g
    WHERE CAST(g.datetime AS timestamptz) >= CAST(:from AS timestamptz)
      AND CAST(g.datetime AS timestamptz) < CAST(:to AS timestamptz)
    ORDER BY CAST(g.datetime AS timestamptz), g.id
    """, nativeQuery = true)
    List<Game> findGamesByDatetimeRange(
            @Param("from") String from,
            @Param("to") String to
    );

    @Query("""
    SELECT g FROM Game g
    WHERE g.period > 0
      AND g.status <> 'Final'
      AND (g.postponed = false OR g.postponed IS NULL)
    """)
    List<Game> findLiveGames();


    @Query("""
    SELECT g FROM Game g
    WHERE g.status = 'Final'
      AND (g.boxScoreSynced = false OR g.boxScoreSynced IS NULL)
      AND g.date >= :fromDate
      AND g.date <= :toDate
    ORDER BY g.date ASC, g.id ASC
    """)
    List<Game> findUnsyncedFinalGames(
            @Param("fromDate") String fromDate,
            @Param("toDate") String toDate
    );

    // Retrieve completed games with both team details
    @Query("""
    SELECT g FROM Game g
    JOIN FETCH g.homeTeam
    JOIN FETCH g.visitorTeam
    WHERE g.status = 'Final'
      AND g.date >= :fromDate
      AND g.date <= :toDate
    ORDER BY g.date ASC, g.id ASC
    """)
    List<Game> findFinalGamesWithTeams(
            @Param("fromDate") String fromDate,
            @Param("toDate") String toDate
    );

    // Find the earliest completed game in a season
    @Query("""
    SELECT MIN(g.date)
    FROM Game g
    WHERE g.season = :season
      AND g.status = 'Final'
    """)
    Optional<String> findFirstFinalGameDate(
            @Param("season") Integer season
    );

    // Retrieve completed games associated with stored highlights
    @Query("""
    SELECT g FROM Game g
    JOIN FETCH g.homeTeam
    JOIN FETCH g.visitorTeam
    WHERE g.id IN :gameIds
      AND g.status = 'Final'
    """)
    List<Game> findFinalGamesWithTeamsByIds(
            @Param("gameIds") List<Long> gameIds
    );
}
