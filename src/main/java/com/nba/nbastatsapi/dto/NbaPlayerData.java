package com.nba.nbastatsapi.dto;

public record NbaPlayerData(
        Integer nbaPlayerId,
        String firstName,
        String lastName,
        String fullName,
        boolean isActive
) {}