package com.nba.nbastatsapi.controller;

import com.nba.nbastatsapi.dto.PageResponse;
import com.nba.nbastatsapi.dto.PlayerDTO;
import com.nba.nbastatsapi.dto.PlayerGameLogDTO;
import com.nba.nbastatsapi.dto.PlayerSeasonStatsDTO;
import com.nba.nbastatsapi.entity.Player;
import com.nba.nbastatsapi.service.PlayerService;
import com.nba.nbastatsapi.service.PlayerStatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/players")
@Tag(name = "Players", description = "NBA player data and synchronization")
public class PlayerController {
    private final PlayerService playerService;
    private final PlayerStatsService playerStatsService;


    @PostMapping("/sync")
    @Operation(summary = "Sync players", description = "Fetch players from balldontlie API using cursor-based pagination and save to database")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Players synced successfully"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<String> syncPlayers(
            @RequestParam(defaultValue = "0") int cursor) {
        String result = playerService.syncPlayers(cursor);
        return ResponseEntity.ok(result);
    }

    @GetMapping
    @Operation(
            summary = "Get all active players",
            description = "Return all active NBA players stored in the database"
    )
    @ApiResponse(
            responseCode = "200",
            description = "List of active players returned successfully"
    )
    public ResponseEntity<List<PlayerDTO>> getAllPlayers() {
        return ResponseEntity.ok(playerService.getAllPlayers());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get player by ID", description = "Return a single player by their database ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Player found"),
            @ApiResponse(responseCode = "404", description = "Player not found")
    })
    public ResponseEntity<PlayerDTO> getPlayerById(@PathVariable Long id) {
        return ResponseEntity.ok(playerService.getPlayerById(id));
    }

    @GetMapping("/search")
    @Operation(
            summary = "Search active players by name",
            description = "Search active players by partial or full name, returning up to 8 results"
    )
    @ApiResponse(
            responseCode = "200",
            description = "Search results returned successfully"
    )
    public ResponseEntity<List<PlayerDTO>> searchPlayers(
            @RequestParam String name) {
        return ResponseEntity.ok(playerService.getPlayerByName(name));
    }

    @GetMapping("/{id}/season-stats")
    public PlayerSeasonStatsDTO getSeasonStats(
            @PathVariable Long id,
            @RequestParam Integer season
    ) {
        return playerStatsService.getSeasonStats(id, season);
    }

    @GetMapping("/{id}/game-logs")
    @Operation(
            summary = "Get player game logs",
            description = "Get all completed game statistics for a player in a specific season, ordered by most recent game"
    )
    @ApiResponse(
            responseCode = "200",
            description = "Player game logs returned successfully"
    )
    public ResponseEntity<List<PlayerGameLogDTO>> getPlayerGameLogs(
            @PathVariable Long id,
            @RequestParam Integer season
    ) {
        return ResponseEntity.ok(
                playerStatsService.getPlayerGameLogs(id, season)
        );
    }

    @GetMapping("/active")
    @Operation(
            summary = "Get active players",
            description = "Return paginated active players with optional team and position filters"
    )
    public ResponseEntity<PageResponse<PlayerDTO>> getActivePlayers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "24") int size,
            @RequestParam(required = false) Long teamId,
            @RequestParam(required = false) String position
    ) {

        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid pagination parameters"
            );
        }

        Page<PlayerDTO> players =
                playerService.getActivePlayers(
                        page, size, teamId, position
                );

        return ResponseEntity.ok(PageResponse.from(players));
    }
    @GetMapping("/nba-ids/preview")
    @Operation(
            summary = "Preview NBA player ID matching",
            description = "Identify unmatched active players without modifying the database"
    )
    public ResponseEntity<String> previewNbaPlayerIds() {
        return ResponseEntity.ok(playerService.previewNbaPlayerIds());
    }
}
