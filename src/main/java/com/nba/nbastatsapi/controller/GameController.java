package com.nba.nbastatsapi.controller;

import com.nba.nbastatsapi.dto.BoxScoreDTO;
import com.nba.nbastatsapi.dto.GameDTO;
import com.nba.nbastatsapi.dto.GameDetailDTO;
import com.nba.nbastatsapi.dto.GameMatchupDTO;
import com.nba.nbastatsapi.entity.Game;
import com.nba.nbastatsapi.repository.GameRepository;
import com.nba.nbastatsapi.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.nba.nbastatsapi.dto.PredictableGameDTO;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/games")
@Tag(name = "Games", description = "NBA game results and synchronization")
public class GameController {
    private final GameService gameService;
    private final BoxScoreService boxScoreService;
    private final GameRepository gameRepository;
    private final BackfillService backfillService;
    private final MatchupService matchupService;
    private final GameDetailService gameDetailService;

    @PostMapping("/sync")
    @Operation(summary = "Sync games", description = "Fetch games from balldontlie API")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Games synced successfully"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<String> syncGames() {
        String result = gameService.syncGames();
        return ResponseEntity.ok(result);
    }

    @PostMapping("/{id}/box-score/sync")
    public void syncBoxScore(@PathVariable Long id) {
        Game game = gameRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Game not found: " + id)
                );
        boxScoreService.syncBoxScore(game.getGameIdFromApi());
    }

    @GetMapping("/{id}/box-score")
    public List<BoxScoreDTO> getBoxScore(@PathVariable Long id) {
        return boxScoreService.getBoxScore(id);
    }


    @GetMapping("/today")
    @Operation(summary = "Get today's games", description = "Return all NBA games scheduled for today (adjusted for Australia timezone)")
    @ApiResponse(responseCode = "200", description = "Today's games returned successfully")
    public ResponseEntity<List<GameDTO>> getTodayGames() {
        return ResponseEntity.ok(gameService.getTodayGames());
    }


    @GetMapping
    @Operation(summary = "Get games by date", description = "Return all games on a specific date")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Games returned successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid date format")
    })
    public ResponseEntity<List<GameDTO>> getGamesByDate(
            @RequestParam String date) {
        return ResponseEntity.ok(gameService.getGamesByDate(date));
    }

    @GetMapping("/range")
    @Operation(
            summary = "Get games by datetime range",
            description = "Return games within a specified UTC datetime range"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Games returned successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid datetime range")
    })
    public ResponseEntity<List<GameDTO>> getGamesByDatetimeRange(
            @RequestParam String from,
            @RequestParam String to) {

        List<GameDTO> games =
                gameService.getGamesByDatetimeRange(from, to);

        return ResponseEntity.ok(games);
    }


    @GetMapping("/recent/{teamId}")
    @Operation(summary = "Get recent games by team", description = "Return the most recent N games for a specific team")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Recent games returned successfully"),
            @ApiResponse(responseCode = "404", description = "Team not found")
    })
    public ResponseEntity<List<GameDTO>> getRecentGamesByTeam(
            @PathVariable Long teamId,
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(gameService.getRecentGames(teamId, limit));
    }
    @GetMapping("/{id}")
    @Operation(
            summary = "Get game details",
            description = "Return a single NBA game by database ID"
    )
    public ResponseEntity<GameDTO> getGameById(
            @PathVariable Long id) {

        return ResponseEntity.ok(gameService.getGameById(id));
    }

    // Test lineup synchronization for a specific game
    @PostMapping("/{id}/lineups/sync")
    public void syncLineups(@PathVariable Long id) {
        Game game = gameRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Game not found"));

        boxScoreService.syncLineups(game.getGameIdFromApi());
    }

    // Trigger a limited box score backfill
    @PostMapping("/box-scores/backfill")
    public ResponseEntity<String> backfillBoxScores() {

        backfillService.backfillBoxScores();

        return ResponseEntity.ok("Box score backfill completed");
    }


    @GetMapping("/{gameId}/matchup")
    @Operation(
            summary = "Get game matchup analysis",
            description = "Return season statistics for both teams in a specific NBA game"
    )
    public GameMatchupDTO getGameMatchup(@PathVariable Long gameId) {
        return matchupService.getGameMatchup(gameId);
    }

    @GetMapping("/{id}/detail")
    @Operation(
            summary = "Get game detail",
            description = "Return game information with pregame matchup and spread when available"
    )
    public ResponseEntity<GameDetailDTO> getGameDetail(
            @PathVariable Long id) {

        GameDetailDTO detail = gameDetailService.getGameDetail(id);

        return ResponseEntity.ok(detail);
    }


    @GetMapping("/team/{teamId}")
    @Operation(
            summary = "Get team games by season",
            description = "Return all games for a specific team and NBA season, including completed and upcoming games"
    )
    public ResponseEntity<List<GameDTO>> getTeamGames(
            @PathVariable Long teamId,
            @RequestParam Integer season) {

        List<GameDTO> games = gameService.getTeamGames(teamId, season);

        return ResponseEntity.ok(games);
    }
    // Retrieve games available for prediction
    @GetMapping("/predictable")
    public ResponseEntity<List<PredictableGameDTO>> getPredictableGames(
            @RequestParam String from,
            @RequestParam String to) {

        return ResponseEntity.ok(
                gameService.getPredictableGames(from, to)
        );
    }

}
