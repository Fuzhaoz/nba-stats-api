package com.nba.nbastatsapi.service;
import org.springframework.transaction.annotation.Transactional;
import com.nba.nbastatsapi.dto.PlayerInjuryApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import com.nba.nbastatsapi.entity.Player;
import com.nba.nbastatsapi.entity.PlayerInjury;
import com.nba.nbastatsapi.repository.PlayerRepository;
import com.nba.nbastatsapi.repository.PlayerInjuryRepository;
import java.time.format.DateTimeParseException;
import java.time.Instant;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class PlayerInjurySyncService {

    private final RestClient restClient;
    private final PlayerRepository playerRepository;
    private final PlayerInjuryRepository playerInjuryRepository;

    private PlayerInjuryApiResponse fetchPlayerInjuries(Long cursor) {

        PlayerInjuryApiResponse response = restClient.get()
                .uri(uriBuilder -> {

                    uriBuilder.path("/player_injuries")
                            .queryParam("per_page", 100);

                    if (cursor != null) {
                        uriBuilder.queryParam("cursor", cursor);
                    }

                    return uriBuilder.build();
                })
                .retrieve()
                .body(PlayerInjuryApiResponse.class);

        if (response == null
                || response.getData() == null
                || response.getMeta() == null) {

            throw new IllegalStateException(
                    "Invalid player injuries response"
            );
        }

        return response;
    }
    public List<PlayerInjuryApiResponse.InjuryData> fetchAllPlayerInjuries() {

        List<PlayerInjuryApiResponse.InjuryData> allInjuries =
                new ArrayList<>();

        Set<Long> seenCursors = new HashSet<>();

        Long cursor = null;

        do {

            PlayerInjuryApiResponse response =
                    fetchPlayerInjuries(cursor);

            allInjuries.addAll(response.getData());

            cursor = response.getMeta().getNextCursor();

            if (cursor != null && !seenCursors.add(cursor)) {
                throw new IllegalStateException(
                        "Repeated injury pagination cursor: " + cursor
                );
            }

        } while (cursor != null);

        return allInjuries;
    }
    @Transactional
    public void syncPlayerInjuries() {

        List<PlayerInjuryApiResponse.InjuryData> injuries =
                fetchAllPlayerInjuries();
        // Prevent accidental data removal from an empty API snapshot
        if (injuries.isEmpty()) {
            throw new IllegalStateException(
                    "Empty injury snapshot. Synchronization aborted."
            );
        }

        Set<Long> currentPlayerIds = new HashSet<>();

        for (PlayerInjuryApiResponse.InjuryData injuryData : injuries) {

            // Find the corresponding player
            Integer apiPlayerId = injuryData.getPlayer().getId();

            Player player = playerRepository
                    .findByPlayerIdFromApi(apiPlayerId)
                    .orElseThrow(() ->
                            new IllegalStateException(
                                    "Player not found: " + apiPlayerId
                            )
                    );

            // Track current injured players
            currentPlayerIds.add(player.getId());

            // Find existing injury or create a new one
            PlayerInjury injury = playerInjuryRepository
                    .findByPlayer_Id(player.getId())
                    .orElseGet(PlayerInjury::new);

            // Map DTO to Entity
            injury.setPlayer(player);
            injury.setStatus(injuryData.getStatus());
            injury.setDescription(injuryData.getDescription());
            injury.setReturnDate(
                    parseReturnDate(injuryData.getReturnDate())
            );
            injury.setUpdatedAt(Instant.now());

            // Insert or update
            playerInjuryRepository.save(injury);
        }

        // Remove records no longer in the latest report
        removeStaleInjuries(currentPlayerIds);
    }
    private LocalDate parseReturnDate(String returnDate) {

        if (returnDate == null || returnDate.isBlank()) {
            return null;
        }

        try {
            return LocalDate.parse(returnDate);

        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private void removeStaleInjuries(Set<Long> currentPlayerIds) {

        List<PlayerInjury> existingInjuries =
                playerInjuryRepository.findAll();

        for (PlayerInjury injury : existingInjuries) {

            Long playerId = injury.getPlayer().getId();

            if (!currentPlayerIds.contains(playerId)) {

                playerInjuryRepository.delete(injury);
            }
        }
    }
}