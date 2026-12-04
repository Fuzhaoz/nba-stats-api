package com.nba.nbastatsapi.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.nba.nbastatsapi.entity.PredictionSide;
import com.nba.nbastatsapi.entity.PredictionStatus;

public record PredictionResponse(

        // Prediction information
        Long id,
        Long gameId,
        PredictionSide side,
        BigDecimal spreadHomeSnapshot,
        PredictionStatus status,
        Instant createdAt,
        Instant updatedAt,

        // Game information
        String date,
        String datetime,
        String gameStatus,

        // Home team information
        String homeTeamName,
        String homeTeamAbbreviation,
        Integer homeTeamScore,

        // Away team information
        String awayTeamName,
        String awayTeamAbbreviation,
        Integer awayTeamScore

) {
}