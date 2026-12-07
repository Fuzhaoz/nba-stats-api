package com.nba.nbastatsapi.controller;

import com.nba.nbastatsapi.entity.User;
import com.nba.nbastatsapi.repository.UserRepository;
import com.nba.nbastatsapi.service.FavoriteService;
import com.nba.nbastatsapi.dto.PlayerDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.nba.nbastatsapi.dto.TeamDTO;
import org.springframework.http.ResponseEntity;
import java.util.List;
@RestController
@RequestMapping("/api/favorites")
@RequiredArgsConstructor
public class FavoriteController {

    // Handle favorite business logic
    private final FavoriteService favoriteService;

    // Retrieve the authenticated user
    private final UserRepository userRepository;

    // Resolve the current user from authentication
    private User getCurrentUser(Authentication authentication) {

        String email = authentication.getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "User not found"
                ));
    }
    // Retrieve the current user's favorite teams
    @GetMapping("/teams")
    public ResponseEntity<List<TeamDTO>> getFavoriteTeams(
            Authentication authentication) {

        User user = getCurrentUser(authentication);

        return ResponseEntity.ok(
                favoriteService.getFavoriteTeams(user)
        );
    }

    // Add a team to favorites
    @PutMapping("/teams/{teamId}")
    public ResponseEntity<Void> addFavoriteTeam(
            @PathVariable Long teamId,
            Authentication authentication) {

        User user = getCurrentUser(authentication);

        favoriteService.addFavoriteTeam(user, teamId);

        return ResponseEntity.noContent().build();
    }

    // Remove a team from favorites
    @DeleteMapping("/teams/{teamId}")
    public ResponseEntity<Void> removeFavoriteTeam(
            @PathVariable Long teamId,
            Authentication authentication) {

        User user = getCurrentUser(authentication);

        favoriteService.removeFavoriteTeam(user, teamId);

        return ResponseEntity.noContent().build();
    }

    // Retrieve the current user's favorite players
    @GetMapping("/players")
    public ResponseEntity<List<PlayerDTO>> getFavoritePlayers(
            Authentication authentication) {

        User user = getCurrentUser(authentication);

        return ResponseEntity.ok(
                favoriteService.getFavoritePlayers(user)
        );
    }

    // Add a player to favorites
    @PutMapping("/players/{playerId}")
    public ResponseEntity<Void> addFavoritePlayer(
            @PathVariable Long playerId,
            Authentication authentication) {

        User user = getCurrentUser(authentication);

        favoriteService.addFavoritePlayer(user, playerId);

        return ResponseEntity.noContent().build();
    }

    // Remove a player from favorites
    @DeleteMapping("/players/{playerId}")
    public ResponseEntity<Void> removeFavoritePlayer(
            @PathVariable Long playerId,
            Authentication authentication) {

        User user = getCurrentUser(authentication);

        favoriteService.removeFavoritePlayer(user, playerId);

        return ResponseEntity.noContent().build();
    }
}