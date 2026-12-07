package com.nba.nbastatsapi.dto;

import lombok.Data;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class PlayerInjuryApiResponse {

    private List<InjuryData> data;

    private Meta meta;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class InjuryData {

        private PlayerData player;

        @JsonProperty("return_date")
        private String returnDate;

        private String description;

        private String status;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PlayerData {

        private Integer id;

        @JsonProperty("team_id")
        private Integer teamId;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Meta {

        @JsonProperty("next_cursor")
        private Long nextCursor;

        @JsonProperty("per_page")
        private Integer perPage;
    }
}