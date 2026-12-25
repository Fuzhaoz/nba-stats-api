package com.nba.nbastatsapi.dto;

public record LeaderboardResponse(
        int rank,
        Long userId,
        String username,
        long wins,
        long losses,
        long totalPredictions,
        double winRate,
        double rating
) {
}