package com.nba.nbastatsapi.service;

import com.nba.nbastatsapi.dto.LeaderboardResponse;
import com.nba.nbastatsapi.dto.PredictionStatsResponse;
import com.nba.nbastatsapi.entity.*;
import com.nba.nbastatsapi.repository.GameOddsRepository;
import com.nba.nbastatsapi.repository.PredictionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import com.nba.nbastatsapi.dto.PredictionResponse;

@Service
@RequiredArgsConstructor
public class PredictionService {

    private final PredictionRepository predictionRepository;
    private final GameOddsRepository gameOddsRepository;

    // Check whether predictions are still allowed
    public boolean isPredictionOpen(Game game) {

        if (Boolean.TRUE.equals(game.getPostponed())) {
            return false;
        }

        if ("Final".equalsIgnoreCase(game.getStatus())) {
            return false;
        }

        if (game.getPeriod() != null && game.getPeriod() > 0) {
            return false;
        }

        if (game.getDatetime() == null ||
                game.getDatetime().isBlank()) {
            return false;
        }

        try {
            Instant gameStartTime =
                    Instant.parse(game.getDatetime());

            return Instant.now().isBefore(gameStartTime);

        } catch (DateTimeParseException e) {
            return false;
        }
    }
    // Create or update a user's prediction before tipoff
    @Transactional
    public Prediction submitPrediction(
            User user,
            Game game,
            PredictionSide side) {

        if (!isPredictionOpen(game)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Prediction is closed"
            );
        }

        // Ensure spread data is available
        GameOdds odds = gameOddsRepository
                .findFirstByGameOrderByIdAsc(game)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Spread is not available"
                        ));

        if (odds.getSpreadHome() == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Spread is not available"
            );
        }

        // Find an existing prediction or create a new one
        Prediction prediction = predictionRepository
                .findByUserAndGame(user, game)
                .orElseGet(Prediction::new);

        if (prediction.getId() == null) {
            prediction.setUser(user);
            prediction.setGame(game);
        }

        prediction.setSide(side);
        prediction.setSpreadHomeSnapshot(odds.getSpreadHome());
        prediction.setStatus(PredictionStatus.PENDING);
        prediction.setUpdatedAt(Instant.now());

        return predictionRepository.save(prediction);
    }


    // Cancel a user's prediction before tipoff.
    @Transactional
    public void cancelPrediction(User user, Game game) {

        if (!isPredictionOpen(game)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Prediction is closed"
            );
        }

        Prediction prediction = predictionRepository
                .findByUserAndGame(user, game)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Prediction not found"
                        )
                );

        if (prediction.getStatus() != PredictionStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Prediction has already been settled"
            );
        }

        predictionRepository.delete(prediction);
    }

    // Determine prediction result using the final score and spread
    private PredictionStatus calculateResult(Prediction prediction) {

        Game game = prediction.getGame();

        int homeScore = game.getHomeTeamScore();
        int awayScore = game.getVisitorTeamScore();

        BigDecimal adjustedMargin =
                BigDecimal.valueOf(homeScore - awayScore)
                        .add(prediction.getSpreadHomeSnapshot());

        // A zero adjusted margin results in a push.
        if (adjustedMargin.signum() == 0) {
            return PredictionStatus.PUSH;
        }

        boolean homeCovers = adjustedMargin.signum() > 0;

        if (prediction.getSide() == PredictionSide.HOME) {
            return homeCovers
                    ? PredictionStatus.WIN
                    : PredictionStatus.LOSS;
        }

        return homeCovers
                ? PredictionStatus.LOSS
                : PredictionStatus.WIN;
    }

    // Find predictions waiting for settlement
    public List<Prediction> getPendingPredictions() {
        return predictionRepository.findByStatus(PredictionStatus.PENDING);
    }

    // Settle pending predictions after games finish
    @Transactional
    public int settlePredictions() {

        List<Prediction> pendingPredictions = getPendingPredictions();
        int settledCount = 0;

        for (Prediction prediction : pendingPredictions) {

            Game game = prediction.getGame();

            // Skip games that are not finished
            if (!"Final".equalsIgnoreCase(game.getStatus())) {
                continue;
            }

            // Skip games without final scores
            if (game.getHomeTeamScore() == null ||
                    game.getVisitorTeamScore() == null) {
                continue;
            }

            // Calculate and save the result
            prediction.setStatus(calculateResult(prediction));
            prediction.setUpdatedAt(Instant.now());

            predictionRepository.save(prediction);
            settledCount++;
        }

        return settledCount;
    }
    // Get the user's prediction history as DTOs
    @Transactional(readOnly = true)
    public List<PredictionResponse> getMyPredictions(User user) {

        List<Prediction> predictions =
                predictionRepository.findByUserOrderByCreatedAtDesc(user);

        return predictions.stream()
                .map(this::toResponse)
                .toList();
    }

    // Get the user's prediction for a specific game
    @Transactional(readOnly = true)
    public Optional<PredictionResponse> getMyPredictionByGame(
            User user,
            Long gameId) {

        return predictionRepository
                .findByUserAndGame_Id(user, gameId)
                .map(this::toResponse);
    }




    // Convert prediction entity to response DTO
    private PredictionResponse toResponse(Prediction prediction) {

        Game game = prediction.getGame();

        Team homeTeam = game.getHomeTeam();
        Team awayTeam = game.getVisitorTeam();

        return new PredictionResponse(

                // Prediction information
                prediction.getId(),
                game.getId(),
                prediction.getSide(),
                prediction.getSpreadHomeSnapshot(),
                prediction.getStatus(),
                prediction.getCreatedAt(),
                prediction.getUpdatedAt(),

                // Game information
                game.getDate(),
                game.getDatetime(),
                game.getStatus(),

                // Home team information
                homeTeam != null ? homeTeam.getFullName() : null,
                homeTeam != null ? homeTeam.getAbbreviation() : null,
                game.getHomeTeamScore(),

                // Away team information
                awayTeam != null ? awayTeam.getFullName() : null,
                awayTeam != null ? awayTeam.getAbbreviation() : null,
                game.getVisitorTeamScore()
        );
    }
    // Calculate prediction statistics for a user
    @Transactional(readOnly = true)
    public PredictionStatsResponse getMyPredictionStats(User user) {

        // Find all predictions for the user
        List<Prediction> predictions =
                predictionRepository.findByUserOrderByCreatedAtDesc(user);


        long totalPredictions = predictions.size();


        long wins = predictions.stream()
                .filter(p -> p.getStatus() == PredictionStatus.WIN)
                .count();


        long losses = predictions.stream()
                .filter(p -> p.getStatus() == PredictionStatus.LOSS)
                .count();

        long pushes = predictions.stream()
                .filter(p -> p.getStatus() == PredictionStatus.PUSH)
                .count();

        long pending = predictions.stream()
                .filter(p -> p.getStatus() == PredictionStatus.PENDING)
                .count();


        long settledPredictions = wins + losses;

        double winRate = settledPredictions == 0
                ? 0.0
                : (double) wins / settledPredictions * 100;

        return new PredictionStatsResponse(
                totalPredictions,
                wins,
                losses,
                pushes,
                pending,
                winRate
        );
    }
    // Generate the leaderboard using Bayesian-adjusted ratings
    @Transactional(readOnly = true)
    public List<LeaderboardResponse> getLeaderboard() {

        // Retrieve prediction statistics from the database
        List<Object[]> results =
                predictionRepository.findLeaderboardStats(
                        PredictionStatus.WIN,
                        PredictionStatus.LOSS
                );

        List<LeaderboardResponse> leaderboard = new ArrayList<>();

        for (Object[] row : results) {

            Long userId = ((Number) row[0]).longValue();
            String username = (String) row[1];
            long wins = ((Number) row[2]).longValue();
            long losses = ((Number) row[3]).longValue();

            // Exclude players who have not completed enough predictions
            if (!LeaderboardRatingCalculator.isEligible(wins, losses)) {
                continue;
            }

            long totalPredictions = wins + losses;

            // Calculate the actual win rate
            double winRate =
                    LeaderboardRatingCalculator.calculateWinRate(
                            wins,
                            losses
                    );

            // Calculate the Bayesian-adjusted rating
            double rating =
                    LeaderboardRatingCalculator.calculateRating(
                            wins,
                            losses
                    );

            leaderboard.add(new LeaderboardResponse(
                    0,
                    userId,
                    username,
                    wins,
                    losses,
                    totalPredictions,
                    winRate,
                    rating
            ));
        }

        // Sort by rating, then by total predictions and user ID
        leaderboard.sort(
                Comparator.comparingDouble(LeaderboardResponse::rating)
                        .reversed()
                        .thenComparing(
                                Comparator.comparingLong(
                                        LeaderboardResponse::totalPredictions
                                ).reversed()
                        )
                        .thenComparing(LeaderboardResponse::userId)
        );

        // Assign ranks after sorting
        List<LeaderboardResponse> rankedLeaderboard =
                new ArrayList<>();

        for (int i = 0; i < leaderboard.size(); i++) {

            LeaderboardResponse player = leaderboard.get(i);

            rankedLeaderboard.add(new LeaderboardResponse(
                    i + 1,
                    player.userId(),
                    player.username(),
                    player.wins(),
                    player.losses(),
                    player.totalPredictions(),
                    player.winRate(),
                    player.rating()
            ));
        }

        return rankedLeaderboard;
    }

}