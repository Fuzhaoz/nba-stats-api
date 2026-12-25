
package com.nba.nbastatsapi.service;

import com.nba.nbastatsapi.dto.GameDTO;
import com.nba.nbastatsapi.dto.GameDetailDTO;
import com.nba.nbastatsapi.entity.Game;
import com.nba.nbastatsapi.repository.GameRepository;
import com.nba.nbastatsapi.repository.GameOddsRepository;
import com.nba.nbastatsapi.entity.Team;
import java.util.List;
import com.nba.nbastatsapi.repository.GameHighlightRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GameDetailServiceTest {

    @Mock
    private GameRepository gameRepository;

    @Mock
    private GameOddsRepository gameOddsRepository;

    @Mock
    private GameService gameService;

    @Mock
    private MatchupService matchupService;

    @Mock
    private GameHighlightRepository gameHighlightRepository;
    @Mock
    private PredictionService predictionService;
    @Mock
    private PlayerInjuryQueryService playerInjuryQueryService;

    @InjectMocks
    private GameDetailService gameDetailService;

    private Game game;

    // Prepare a game with both teams for each test.
    @BeforeEach
    void setUp() {

        Team homeTeam = new Team();
        homeTeam.setId(2L);

        Team visitorTeam = new Team();
        visitorTeam.setId(22L);

        game = new Game();
        game.setId(1496L);

        game.setHomeTeam(homeTeam);
        game.setVisitorTeam(visitorTeam);

        game.setDatetime(
                Instant.now()
                        .plus(1, ChronoUnit.DAYS)
                        .toString()
        );

        game.setPeriod(0);
        game.setStatus("Upcoming");
    }

    @Test
    void shouldReturnGameDetailForLiveGame() {

        // Arrange
        game.setPeriod(2);
        game.setStatus("In Progress");

        GameDTO gameDTO = GameDTO.builder()
                .gameId(1496L)
                .status("In Progress")
                .homeTeamName("Celtics")
                .visitorTeamName("Magic")
                .build();

        when(gameRepository.findById(1496L))
                .thenReturn(Optional.of(game));

        when(gameService.getGameById(1496L))
                .thenReturn(gameDTO);
        // Simulate empty injury reports for both teams.
        when(playerInjuryQueryService.getInjuriesByTeam(2L))
                .thenReturn(List.of());

        when(playerInjuryQueryService.getInjuriesByTeam(22L))
                .thenReturn(List.of());

        // Act
        GameDetailDTO result =
                gameDetailService.getGameDetail(1496L);

        // Assert
        assertNotNull(result);
        assertSame(gameDTO, result.getGame());
        assertNull(result.getMatchup());
        assertNull(result.getSpreadHome());
        assertTrue(result.getHomeInjuries().isEmpty());
        assertTrue(result.getVisitorInjuries().isEmpty());
        verifyNoInteractions(
                matchupService,
                gameOddsRepository
        );
    }
}
