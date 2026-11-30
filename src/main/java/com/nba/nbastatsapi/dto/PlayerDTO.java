package com.nba.nbastatsapi.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PlayerDTO {
    private Long playerId;
    private String firstName;
    private String lastName;
    private String position;
    private String height;
    private String weight;
    private String jerseyNumber;
    private String college;
    private String country;
    private Long teamId;
    private String teamName;
    private String teamAbbreviation;
    private Integer draftYear;
    private Integer draftRound;
    private Integer draftNumber;
    private String imageUrl;




}
