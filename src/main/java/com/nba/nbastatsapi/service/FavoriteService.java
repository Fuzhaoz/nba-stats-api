package com.nba.nbastatsapi.service;

import com.nba.nbastatsapi.repository.FavoriteTeamRepository;
import com.nba.nbastatsapi.repository.FavoritePlayerRepository;
import com.nba.nbastatsapi.repository.TeamRepository;
import com.nba.nbastatsapi.repository.PlayerRepository;
import com.nba.nbastatsapi.entity.FavoriteTeam;
import com.nba.nbastatsapi.entity.Team;
import com.nba.nbastatsapi.entity.User;
import com.nba.nbastatsapi.dto.TeamDTO;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.nba.nbastatsapi.entity.FavoritePlayer;
import com.nba.nbastatsapi.entity.Player;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.nba.nbastatsapi.dto.PlayerDTO;

@Service
@RequiredArgsConstructor
public class FavoriteService {

    // Manage favorite records
    private final FavoriteTeamRepository favoriteTeamRepository;
    private final FavoritePlayerRepository favoritePlayerRepository;

    // Access existing NBA entities
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final TeamService teamService;
    // Reuse the existing player DTO conversion
    private final PlayerService playerService;

    // Add a team to the user's favorites
    @Transactional
    public void addFavoriteTeam(User user, Long teamId) {

        // Verify that the team exists
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Team not found"
                ));

        // Prevent duplicate favorites
        if (favoriteTeamRepository.existsByUser_IdAndTeam_Id(
                user.getId(), teamId)) {
            return;
        }

        // Create a new favorite record
        FavoriteTeam favoriteTeam = new FavoriteTeam();

        favoriteTeam.setUser(user);
        favoriteTeam.setTeam(team);

        // Persist the favorite record
        favoriteTeamRepository.save(favoriteTeam);
    }


    // Remove a team from the user's favorites
    @Transactional
    public void removeFavoriteTeam(User user, Long teamId) {

        // Delete only the current user's favorite record
        favoriteTeamRepository.deleteByUser_IdAndTeam_Id(
                user.getId(),
                teamId
        );
    }


    // Retrieve all favorite teams of the current user
    @Transactional(readOnly = true)
    public List<TeamDTO> getFavoriteTeams(User user) {

        return favoriteTeamRepository
                .findByUser_IdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(FavoriteTeam::getTeam)
                .map(teamService::convertToDTO)
                .toList();
    }
    // Add a player to the user's favorites
    @Transactional
    public void addFavoritePlayer(User user, Long playerId) {

        // Verify that the player exists
        Player player = playerRepository.findById(playerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Player not found"
                ));

        // Prevent duplicate favorites
        if (favoritePlayerRepository.existsByUser_IdAndPlayer_Id(
                user.getId(), playerId)) {
            return;
        }

        // Create a new favorite record
        FavoritePlayer favoritePlayer = new FavoritePlayer();

        favoritePlayer.setUser(user);
        favoritePlayer.setPlayer(player);

        // Persist the favorite record
        favoritePlayerRepository.save(favoritePlayer);
    }

    // Remove a player from the user's favorites
    @Transactional
    public void removeFavoritePlayer(User user, Long playerId) {

        // Delete only the current user's favorite record
        favoritePlayerRepository.deleteByUser_IdAndPlayer_Id(
                user.getId(),
                playerId
        );
    }

    // Retrieve all favorite players of the current user
    @Transactional(readOnly = true)
    public List<PlayerDTO> getFavoritePlayers(User user) {

        return favoritePlayerRepository
                .findByUser_IdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(FavoritePlayer::getPlayer)
                .map(playerService::convertToDTO)
                .toList();
    }
}