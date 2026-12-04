package com.nba.nbastatsapi.service;

import com.nba.nbastatsapi.dto.GameDTO;
import com.nba.nbastatsapi.dto.GameDetailDTO;
import com.nba.nbastatsapi.ecxeption.ResourceNotFoundException;
import com.nba.nbastatsapi.entity.Game;
import com.nba.nbastatsapi.repository.GameRepository;
import com.nba.nbastatsapi.repository.GameOddsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.nba.nbastatsapi.dto.GameMatchupDTO;
import com.nba.nbastatsapi.entity.GameOdds;
import java.math.BigDecimal;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class GameDetailService {

    private final GameRepository gameRepository;
    private final GameOddsRepository gameOddsRepository;
    private final GameService gameService;
    private final MatchupService matchupService;
    private final PredictionService predictionService;

    public GameDetailDTO getGameDetail(Long gameId) {

        // Find the game in the database
        Game game = gameRepository.findById(gameId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Game not found: " + gameId
                        )
                );


        GameDTO gameDTO = gameService.getGameById(gameId);


        boolean upcoming = predictionService.isPredictionOpen(game);


        GameMatchupDTO matchup = null;
        BigDecimal spreadHome = null;

        if (upcoming) {

            // Retrieve the matchup analysis
            try {
                matchup = matchupService.getGameMatchup(gameId);
            } catch (ResourceNotFoundException e) {
                // Missing season stats should not prevent game details
                if (e.getMessage() == null
                        || !e.getMessage().contains("season stats not found")) {
                    throw e;
                }
            }

            // Retrieve the stored odds for this game
            spreadHome = gameOddsRepository
                    .findFirstByGameOrderByIdAsc(game)
                    .map(GameOdds::getSpreadHome)
                    .orElse(null);
        }

        // Predictions require an upcoming game and available spread
        boolean predictionOpen = upcoming && spreadHome != null;

        return GameDetailDTO.builder()
                .game(gameDTO)
                .matchup(matchup)
                .spreadHome(spreadHome)
                .predictionOpen(predictionOpen)
                .build();
    }


}