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
import com.nba.nbastatsapi.dto.PlayerInjuryDTO;
import java.util.List;
import com.nba.nbastatsapi.entity.GameHighlight;
import com.nba.nbastatsapi.repository.GameHighlightRepository;
import java.time.temporal.ChronoUnit;
@Service
@RequiredArgsConstructor
public class GameDetailService {

    private final GameRepository gameRepository;
    private final GameOddsRepository gameOddsRepository;
    private final GameService gameService;
    private final MatchupService matchupService;
    private final PredictionService predictionService;
    private final PlayerInjuryQueryService playerInjuryQueryService;
    private final GameHighlightRepository gameHighlightRepository;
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
        List<PlayerInjuryDTO> homeInjuries = List.of();
        List<PlayerInjuryDTO> visitorInjuries = List.of();

        // Retrieve injury reports for both teams
        homeInjuries = playerInjuryQueryService
                .getInjuriesByTeam(game.getHomeTeam().getId());

        visitorInjuries = playerInjuryQueryService
                .getInjuriesByTeam(game.getVisitorTeam().getId());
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
                .homeInjuries(homeInjuries)
                .visitorInjuries(visitorInjuries)
                .highlightVideoId(getHighlightVideoId(game))
                .build();
    }
    // Retrieve a recently verified highlight for a completed game
    private String getHighlightVideoId(Game game) {

        if (!"Final".equals(game.getStatus())) {
            return null;
        }

        Instant cutoff = Instant.now().minus(29, ChronoUnit.DAYS);

        return gameHighlightRepository.findById(game.getId())
                .filter(highlight ->
                        highlight.getLastVerifiedAt().isAfter(cutoff))
                .map(GameHighlight::getYoutubeVideoId)
                .orElse(null);
    }

}