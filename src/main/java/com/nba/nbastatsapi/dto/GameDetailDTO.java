package com.nba.nbastatsapi.dto;

import lombok.Builder;
import lombok.Getter;
import java.math.BigDecimal;
import java.util.List;

@Getter
@Builder
public class GameDetailDTO {

    private GameDTO game;

    private GameMatchupDTO matchup;

    private BigDecimal spreadHome;

    private boolean predictionOpen;

    private List<PlayerInjuryDTO> homeInjuries;

    private List<PlayerInjuryDTO> visitorInjuries;
    private String highlightVideoId;
}