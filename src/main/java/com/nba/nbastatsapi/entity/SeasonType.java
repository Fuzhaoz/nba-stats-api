package com.nba.nbastatsapi.entity;

public enum SeasonType {

    PRESEASON("preseason"),
    REGULAR("regular"),
    IST("ist"),
    PLAY_IN("playin"),
    PLAYOFFS("playoffs");

    // API query parameter value
    private final String apiValue;

    // Initialize the API value
    SeasonType(String apiValue) {
        this.apiValue = apiValue;
    }

    // Return the value used by the external API
    public String getApiValue() {
        return apiValue;
    }
}