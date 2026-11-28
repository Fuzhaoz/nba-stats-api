package com.nba.nbastatsapi.service;

import com.nba.nbastatsapi.entity.Game;
import com.nba.nbastatsapi.repository.GameRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.ZoneId;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class LiveBoxScoreService {

    private final GameRepository gameRepository;
    private final BoxScoreService boxScoreService;

    public void syncLiveBoxScores() {

        List<Game> liveGames = gameRepository.findLiveGames();

        for (Game game : liveGames) {
            try {
                boxScoreService.syncBoxScore(
                        game.getGameIdFromApi()
                );

                log.info("Live box score synced: {}", game.getId());

            } catch (Exception e) {
                log.error(
                        "Failed to sync live box score: {}",
                        game.getId(),
                        e
                );
            }
        }
    }


    public void syncFinalBoxScores() {

        LocalDate today = LocalDate.now(
                ZoneId.of("America/New_York")
        );

        List<Game> finalGames =
                gameRepository.findUnsyncedFinalGames(
                        today.minusDays(1).toString(),
                        today.toString()
                );

        for (Game game : finalGames) {

            try {
                Integer gameIdFromApi = game.getGameIdFromApi();

                if (gameIdFromApi == null) {
                    log.warn("Game {} has no API ID", game.getId());
                    continue;
                }

                boxScoreService.syncBoxScore(gameIdFromApi);
                boxScoreService.syncLineups(gameIdFromApi);

                game.setBoxScoreSynced(true);
                gameRepository.save(game);

                log.info("Final box score synced: {}", game.getId());

            } catch (Exception e) {
                log.error(
                        "Failed to sync final box score: {}",
                        game.getId(),
                        e
                );
            }
        }
    }
}