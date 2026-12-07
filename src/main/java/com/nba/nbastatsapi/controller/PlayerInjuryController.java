package com.nba.nbastatsapi.controller;
import com.nba.nbastatsapi.dto.PlayerInjuryDTO;
import com.nba.nbastatsapi.service.PlayerInjuryQueryService;
import java.util.List;
import com.nba.nbastatsapi.service.PlayerInjurySyncService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/injuries")
@RequiredArgsConstructor
@Tag(name = "Player Injuries")
public class PlayerInjuryController {

    private final PlayerInjurySyncService playerInjurySyncService;
    private final PlayerInjuryQueryService playerInjuryQueryService;

    @PostMapping("/sync")
    public ResponseEntity<String> syncPlayerInjuries() {

        playerInjurySyncService.syncPlayerInjuries();

        return ResponseEntity.ok(
                "Player injuries synced successfully"
        );
    }
    // Retrieve the injury report for a specific team
    @GetMapping("/team/{teamId}")
    public ResponseEntity<List<PlayerInjuryDTO>> getInjuriesByTeam(
            @PathVariable Long teamId) {

        return ResponseEntity.ok(
                playerInjuryQueryService.getInjuriesByTeam(teamId)
        );
    }
    // Retrieve injury information for a specific player
    @GetMapping("/player/{playerId}")
    public ResponseEntity<PlayerInjuryDTO> getInjuryByPlayer(
            @PathVariable Long playerId) {

        return ResponseEntity.of(
                playerInjuryQueryService.getInjuryByPlayer(playerId)
        );
    }

}