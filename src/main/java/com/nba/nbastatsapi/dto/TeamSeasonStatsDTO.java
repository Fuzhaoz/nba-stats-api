
package com.nba.nbastatsapi.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class TeamSeasonStatsDTO {

    private Long teamId;
    private Integer season;

    private Double ppg;
    private Double rpg;
    private Double apg;

    private Double fgPct;
    private Double fg3Pct;
    private Double ftPct;

    private Double spg;
    private Double bpg;
    private Double turnovers;
    private Double plusMinus;


    private Integer ppgRank;
    private Integer rpgRank;
    private Integer apgRank;

    private Integer fgPctRank;
    private Integer fg3PctRank;
    private Integer ftPctRank;

    private Integer spgRank;
    private Integer bpgRank;
    private Integer turnoversRank;
    private Integer plusMinusRank;

}
