package com.nba.nbastatsapi.service;
import java.util.Optional;
import com.nba.nbastatsapi.dto.PlayerInjuryDTO;
import com.nba.nbastatsapi.entity.Player;
import com.nba.nbastatsapi.entity.PlayerInjury;
import com.nba.nbastatsapi.repository.PlayerInjuryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PlayerInjuryQueryService {

    private final PlayerInjuryRepository playerInjuryRepository;

    // Convert a player injury entity into a response DTO
    private PlayerInjuryDTO toDTO(PlayerInjury injury) {

        Player player = injury.getPlayer();

        PlayerInjuryDTO dto = new PlayerInjuryDTO();

        dto.setPlayerId(player.getId());
        dto.setFirstName(player.getFirstName());
        dto.setLastName(player.getLastName());
        dto.setNbaPlayerId(player.getNbaPlayerId());
        dto.setJerseyNumber(player.getJerseyNumber());

        if (player.getTeam() != null) {
            dto.setTeamId(player.getTeam().getId());
        }

        dto.setStatus(injury.getStatus());
        dto.setDescription(injury.getDescription());
        dto.setReturnDate(injury.getReturnDate());
        dto.setUpdatedAt(injury.getUpdatedAt());

        return dto;
    }

    // Retrieve injury records for a specific team
    @Transactional(readOnly = true)
    public List<PlayerInjuryDTO> getInjuriesByTeam(Long teamId) {

        return playerInjuryRepository
                .findByPlayer_Team_Id(teamId)
                .stream()
                .map(this::toDTO)
                .toList();
    }
    // Retrieve injury information for a specific player
    @Transactional(readOnly = true)
    public Optional<PlayerInjuryDTO> getInjuryByPlayer(Long playerId) {

        return playerInjuryRepository
                .findByPlayer_Id(playerId)
                .map(this::toDTO);
    }
}