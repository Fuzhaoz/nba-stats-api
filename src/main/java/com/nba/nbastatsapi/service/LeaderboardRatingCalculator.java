package com.nba.nbastatsapi.service;

public final class LeaderboardRatingCalculator {

    private static final int MIN_PREDICTIONS = 3;

    private static final double PRIOR_WINS = 5.0;

    private static final double PRIOR_TOTAL = 10.0;

    private LeaderboardRatingCalculator() {
    }

    // Check whether a player qualifies for the leaderboard
    public static boolean isEligible(long wins, long losses) {

        return wins + losses >= MIN_PREDICTIONS;
    }

    // Calculate the player's actual win rate
    public static double calculateWinRate(long wins, long losses) {

        long total = wins + losses;

        return total == 0
                ? 0.0
                : (double) wins / total * 100;
    }

    // Calculate the Bayesian-adjusted leaderboard rating
    public static double calculateRating(long wins, long losses) {

        return (wins + PRIOR_WINS)
                / (wins + losses + PRIOR_TOTAL)
                * 100;
    }
}