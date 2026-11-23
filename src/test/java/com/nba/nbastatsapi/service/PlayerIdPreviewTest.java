
package com.nba.nbastatsapi.service;

import com.nba.nbastatsapi.entity.Player;
import com.nba.nbastatsapi.repository.PlayerRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class PlayerIdPreviewTest {

    @Test
    void shouldPreviewMatchesWithoutSaving() {

        PlayerRepository playerRepository =
                mock(PlayerRepository.class);

        NbaPlayerLookupService lookupService =
                mock(NbaPlayerLookupService.class);

        Player curry = new Player();
        curry.setFirstName("Stephen");
        curry.setLastName("Curry");

        when(playerRepository.findAll())
                .thenReturn(List.of(curry));

        when(lookupService.findNbaPlayerId("Stephen", "Curry"))
                .thenReturn(201939);

        // Use the existing PlayerService constructor dependencies
        PlayerService playerService = new PlayerService(
                playerRepository,
                null,
                null,
                lookupService
        );

        String result = playerService.previewNbaPlayerIds();

        assertTrue(result.contains("New matches: 1"));

        // Verify that preview mode never writes to the database
        verify(playerRepository, never()).save(any(Player.class));
    }
}
