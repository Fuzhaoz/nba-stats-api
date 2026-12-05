package com.nba.nbastatsapi.service;

import com.nba.nbastatsapi.dto.GameDTO;
import com.nba.nbastatsapi.ecxeption.ResourceNotFoundException;
import com.nba.nbastatsapi.entity.Game;
import com.nba.nbastatsapi.entity.SeasonType;
import com.nba.nbastatsapi.entity.Team;
import com.nba.nbastatsapi.repository.GameRepository;
import com.nba.nbastatsapi.repository.TeamRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import com.nba.nbastatsapi.dto.PredictableGameDTO;
import com.nba.nbastatsapi.repository.GameOddsRepository;
import com.nba.nbastatsapi.entity.GameOdds;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
@RequiredArgsConstructor
@Slf4j
public class GameService {
    private final RestClient restClient;
    private final GameRepository gameRepository;
    private final TeamRepository teamRepository;
    private final SeasonService seasonService;
    // Check prediction eligibility
    private final PredictionService predictionService;

    // Retrieve stored game spreads
    private final GameOddsRepository gameOddsRepository;


    // Synchronize all supported game types for the current season
    public String syncGames() {
        int season = seasonService.getCurrentSeason();
        int totalGames = 0;

        totalGames += syncGamesBySeasonType(season, SeasonType.REGULAR);
        totalGames += syncGamesBySeasonType(season, SeasonType.IST);
        totalGames += syncGamesBySeasonType(season, SeasonType.PLAY_IN);
        totalGames += syncGamesBySeasonType(season, SeasonType.PLAYOFFS);

        return "Season " + season + " sync complete! Total games: " + totalGames;
    }


    // Synchronize games for a specific season and season type
    private int syncGamesBySeasonType(int season, SeasonType seasonType) {
        Integer cursor = null;
        int totalGames = 0;

        do {
            Integer currentCursor = cursor;

            Map response = restClient.get()
                    .uri(uriBuilder -> {
                        var builder = uriBuilder
                                .path("/games")
                                .queryParam("seasons[]", season)
                                .queryParam("season_type", seasonType.getApiValue())
                                .queryParam("per_page", 100);

                        if (currentCursor != null) {
                            builder.queryParam("cursor", currentCursor);
                        }

                        return builder.build();
                    })
                    .retrieve()
                    .body(Map.class);

            if (response == null) {
                throw new IllegalStateException("Empty API response");
            }

            List<Map> games = (List<Map>) response.get("data");

            if (games == null) {
                throw new IllegalStateException("Missing games data");
            }

            for (Map gameData : games) {
                saveGame(gameData, seasonType);
            }

            totalGames += games.size();

            Map meta = (Map) response.get("meta");

            Object nextCursor = meta == null
                    ? null
                    : meta.get("next_cursor");

            cursor = nextCursor == null
                    ? null
                    : ((Number) nextCursor).intValue();

        } while (cursor != null);

        return totalGames;
    }

    // Save a game without changing its season type
    private void saveGame(Map gameData) {
        saveGame(gameData, null);
    }

    // Save a game with an optional season type
    private void saveGame(Map gameData, SeasonType seasonType) {
        Integer apiId = (Integer) gameData.get("id");
        Game game = gameRepository.findByGameIdFromApi(apiId)
                .orElse(new Game());

        game.setGameIdFromApi(apiId);
        game.setDate((String) gameData.get("date"));
        game.setSeason((Integer) gameData.get("season"));
        game.setStatus((String) gameData.get("status"));
        game.setPeriod((Integer) gameData.get("period"));
        game.setTime((String) gameData.get("time"));
        game.setPostseason((Boolean) gameData.get("postseason"));
        game.setPostponed((Boolean) gameData.get("postponed"));
        game.setHomeTeamScore((Integer) gameData.get("home_team_score"));
        game.setVisitorTeamScore((Integer) gameData.get("visitor_team_score"));
        game.setDatetime((String) gameData.get("datetime"));
        game.setIstStage((String) gameData.get("ist_stage"));
        // Update season type only when explicitly provided
        if (seasonType != null) {
            game.setSeasonType(seasonType);
        }
        game.setStatusState((String) gameData.get("status_state"));
        game.setHomeQ1((Integer) gameData.get("home_q1"));
        game.setHomeQ2((Integer) gameData.get("home_q2"));
        game.setHomeQ3((Integer) gameData.get("home_q3"));
        game.setHomeQ4((Integer) gameData.get("home_q4"));
        game.setHomeOt1((Integer) gameData.get("home_ot1"));
        game.setHomeOt2((Integer) gameData.get("home_ot2"));
        game.setHomeOt3((Integer) gameData.get("home_ot3"));
        game.setVisitorQ1((Integer) gameData.get("visitor_q1"));
        game.setVisitorQ2((Integer) gameData.get("visitor_q2"));
        game.setVisitorQ3((Integer) gameData.get("visitor_q3"));
        game.setVisitorQ4((Integer) gameData.get("visitor_q4"));
        game.setVisitorOt1((Integer) gameData.get("visitor_ot1"));
        game.setVisitorOt2((Integer) gameData.get("visitor_ot2"));
        game.setVisitorOt3((Integer) gameData.get("visitor_ot3"));

        Map homeTeamData = (Map) gameData.get("home_team");
        if (homeTeamData != null) {
            Integer teamApiId = (Integer) homeTeamData.get("id");
            Optional<Team> homeTeam = teamRepository.findByTeamIdFromApi(teamApiId);
            homeTeam.ifPresent(game::setHomeTeam);
        }

        Map visitorTeamData = (Map) gameData.get("visitor_team");
        if (visitorTeamData != null) {
            Integer teamApiId = (Integer) visitorTeamData.get("id");
            Optional<Team> visitorTeam = teamRepository.findByTeamIdFromApi(teamApiId);
            visitorTeam.ifPresent(game::setVisitorTeam);
        }

        gameRepository.save(game);
    }

    private GameDTO convertGameDTO(Game game){
       Team homeTeam = game.getHomeTeam();
       Team visitorTeam = game.getVisitorTeam();
        return GameDTO.builder()
                .date(game.getDate())
                .datetime(game.getDatetime())
                .status(determineGameStatus(game))
                .period(game.getPeriod())
                .time(game.getTime())
                .postseason(game.getPostseason())
                .seasonType(game.getSeasonType())
                .istStage(game.getIstStage())
                .homeTeamName(homeTeam != null ? homeTeam.getName() : null)
                .homeTeamAbbreviation(homeTeam  != null ? homeTeam .getAbbreviation() : null)
                .homeTeamScore(game.getHomeTeamScore())
                .gameId(game.getId())
                .homeTeamId(homeTeam != null ? homeTeam.getId() : null)
                .visitorTeamId(visitorTeam != null ? visitorTeam.getId() : null)
                .homeQ1(game.getHomeQ1())
                .homeQ2(game.getHomeQ2())
                .homeQ3(game.getHomeQ3())
                .homeQ4(game.getHomeQ4())
                .homeOt1(game.getHomeOt1())
                .homeOt2(game.getHomeOt2())
                .homeOt3(game.getHomeOt3())
                .visitorTeamName(visitorTeam != null ? visitorTeam.getName() : null)
                .visitorTeamAbbreviation(visitorTeam != null ? visitorTeam.getAbbreviation() : null)
                .visitorTeamScore(game.getVisitorTeamScore())
                .visitorQ1(game.getVisitorQ1())
                .visitorQ2(game.getVisitorQ2())
                .visitorQ3(game.getVisitorQ3())
                .visitorQ4(game.getVisitorQ4())
                .visitorOt1(game.getVisitorOt1())
                .visitorOt2(game.getVisitorOt2())
                .visitorOt3(game.getVisitorOt3())
                .winner(determineWinner(game))
                .boxScoreSynced(game.getBoxScoreSynced())
                .build();

    }

    private String determineGameStatus(Game game) {

        if (Boolean.TRUE.equals(game.getPostponed())) {
            return "Postponed";
        }

        if ("Final".equals(game.getStatus())) {
            return "Final";
        }

        if (game.getPeriod() != null && game.getPeriod() > 0) {
            return "Live";
        }

        return "Upcoming";
    }


    private String determineWinner(Game game) {

        if (!"Final".equals(game.getStatus())) {
            return null;
        }

        Integer homeScore = game.getHomeTeamScore();
        Integer visitorScore = game.getVisitorTeamScore();

        if (homeScore == null || visitorScore == null) {
            return null;
        }

        if (homeScore > visitorScore) {
            return game.getHomeTeam() != null
                    ? game.getHomeTeam().getName()
                    : null;
        }

        if (visitorScore > homeScore) {
            return game.getVisitorTeam() != null
                    ? game.getVisitorTeam().getName()
                    : null;
        }

        return null;
    }

    private boolean shouldSyncGamesByDate(LocalDate date) {

        List<Game> games = gameRepository.findByDate(date.toString());

        Instant now = Instant.now();

        // Start polling 15 minutes before tip-off
        Instant syncThreshold = now.plusSeconds(15 * 60);

        for (Game game : games) {

            // Skip postponed and completed games
            if (Boolean.TRUE.equals(game.getPostponed())
                    || "Final".equals(game.getStatus())) {
                continue;
            }

            // Continue syncing live games
            if (game.getPeriod() != null && game.getPeriod() > 0) {
                return true;
            }

            // Check the scheduled start time
            if (game.getDatetime() == null) {
                continue;
            }

            try {
                Instant gameStart = Instant.parse(game.getDatetime());

                if (!gameStart.isAfter(syncThreshold)) {
                    return true;
                }

            } catch (DateTimeParseException e) {
                log.warn("Invalid datetime for game {}", game.getId());
            }
        }

        return false;
    }

    public GameDTO getGameById(Long gameId) {

        Game game = gameRepository.findById(gameId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Game not found with id: " + gameId
                        )
                );

        return convertGameDTO(game);
    }



    public List<GameDTO> getTodayGames() {
        LocalDate sydneyToday = LocalDate.now(
                ZoneId.of("Australia/Sydney")
        );

        LocalDate nbaGameDate = sydneyToday.minusDays(1);

        return gameRepository.findByDate(nbaGameDate.toString())
                .stream()
                .map(this::convertGameDTO)
                .toList();
    }

    public List<GameDTO> getGamesByDate(String date) {
        return gameRepository.findByDate(date).stream()
                .map(this::convertGameDTO)
                .toList();
    }

    public List<GameDTO> getGamesByDatetimeRange(String from, String to) {

        Instant start;
        Instant end;

        try {
            start = Instant.parse(from);
            end = Instant.parse(to);
        } catch (DateTimeParseException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid datetime format"
            );
        }

        if (!start.isBefore(end)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Start time must be before end time"
            );
        }

        return gameRepository.findGamesByDatetimeRange(
                        start.toString(),
                        end.toString()
                )
                .stream()
                .map(this::convertGameDTO)
                .toList();
    }


    public List<GameDTO> getRecentGames(Long teamId, int limit) {
        teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found with id: " + teamId));

        return gameRepository.findRecentGamesByTeamId(teamId, limit)
                .stream()
                .map(this::convertGameDTO)
                .toList();
    }

    public void syncTodayGames() {

        LocalDate today = seasonService.getNbaToday();
        LocalDate yesterday = today.minusDays(1);

        // Sync today's games only when necessary
        if (shouldSyncGamesByDate(today)) {
            syncGamesByDate(today);
        }

        // Continue syncing unfinished games from yesterday
        if (shouldSyncGamesByDate(yesterday)) {
            syncGamesByDate(yesterday);
        }
    }

    //sync games when the application start to prevent miss games
    public int syncGamesByDate(LocalDate date) {
        String dateString = date.toString();

        Map response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/games")
                        .queryParam("dates[]", dateString)
                        .queryParam("per_page", 100)
                        .build())
                .retrieve()
                .body(Map.class);

        if (response == null || response.get("data") == null) {
            throw new IllegalStateException(
                    "Failed to fetch games for " + dateString
            );
        }

        List<Map> games = (List<Map>) response.get("data");

        for (Map game : games) {
            saveGame(game);
        }

        log.info("Synced {} games for {}", games.size(), dateString);

        return games.size();
    }

    // Synchronize recent and upcoming schedules
    public int syncSchedule() {
        LocalDate today = seasonService.getNbaToday();

        return syncGamesByDateRange(
                today.minusDays(1),
                today.plusDays(10)
        );
    }

    // Synchronize all supported game types within a date range
    public int syncGamesByDateRange(
            LocalDate startDate,
            LocalDate endDate) {

        int totalGames = 0;

        totalGames += syncScheduleBySeasonType(startDate, endDate, SeasonType.REGULAR);
        totalGames += syncScheduleBySeasonType(startDate, endDate, SeasonType.IST);
        totalGames += syncScheduleBySeasonType(startDate, endDate, SeasonType.PLAY_IN);
        totalGames += syncScheduleBySeasonType(startDate, endDate, SeasonType.PLAYOFFS);

        return totalGames;
    }

    // Synchronize recent and upcoming game schedules
    // Synchronize a date range for a specific season type
    private int syncScheduleBySeasonType(
            LocalDate startDate,
            LocalDate endDate,
            SeasonType seasonType) {

        // Fetch games within the schedule window
        Map response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/games")
                        .queryParam("start_date", startDate.toString())
                        .queryParam("end_date", endDate.toString())
                        .queryParam("season_type", seasonType.getApiValue())
                        .queryParam("per_page", 100)
                        .build())
                .retrieve()
                .body(Map.class);

        // Validate the API response
        if (response == null || response.get("data") == null) {
            throw new IllegalStateException(
                    "Failed to fetch games from "
                            + startDate + " to " + endDate
            );
        }

        // Extract and save games
        List<Map> games = (List<Map>) response.get("data");

        for (Map gameData : games) {
            saveGame(gameData, seasonType);
        }

        return games.size();
    }



    public List<GameDTO> getTeamGames(Long teamId, Integer season) {
        teamRepository.findById(teamId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Team not found with id: " + teamId
                        )
                );

        return gameRepository.findTeamGamesBySeason(teamId, season)
                .stream()
                .map(this::convertGameDTO)
                .toList();
    }

    public List<PredictableGameDTO> getPredictableGames(
            String from, String to) {

        // Retrieve games within the requested time range
        List<Game> games =
                gameRepository.findGamesByDatetimeRange(from, to);

        // Store games available for prediction
        List<PredictableGameDTO> predictableGames =
                new ArrayList<>();

        for (Game game : games) {


            // Skip games that are closed for prediction
            if (!predictionService.isPredictionOpen(game)) {
                continue;
            }

            // Retrieve the home team's spread
            BigDecimal spreadHome = gameOddsRepository
                    .findFirstByGameOrderByIdAsc(game)
                    .map(GameOdds::getSpreadHome)
                    .orElse(null);

            // Skip games without spread data
            if (spreadHome == null) {
                continue;
            }
            // Convert the game entity into a DTO
            GameDTO gameDTO = convertGameDTO(game);

            // Combine game information and spread
            PredictableGameDTO predictableGame =
                    new PredictableGameDTO(gameDTO, spreadHome);

            // Add the eligible game to the result list
            predictableGames.add(predictableGame);
        }
        return predictableGames;
    }

}
