package com.nba.nbastatsapi.dto;

import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;

// Response DTO for player injury and availability information
@Data
public class PlayerInjuryDTO {

    private Long playerId;

    private String firstName;

    private String lastName;

    private Integer nbaPlayerId;

    private String jerseyNumber;

    private Long teamId;

    private String status;

    private String description;

    private LocalDate returnDate;

    private Instant updatedAt;
}