package com.nba.nbastatsapi.dto;

import java.math.BigDecimal;

// Game information with its available prediction spread
public record PredictableGameDTO(
        GameDTO game,
        BigDecimal spreadHome
) {
}