package com.nba.nbastatsapi.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

// Response returned by the YouTube videos API
@JsonIgnoreProperties(ignoreUnknown = true)
public record YouTubeVideoResponse(
        List<VideoItem> items
) {

    // Details of an individual YouTube video
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record VideoItem(
            String id,
            Snippet snippet,
            Status status
    ) {
    }

    // Video title and channel information
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Snippet(
            String title,
            String channelId
    ) {
    }

    // Video visibility and embedding permissions
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Status(
            String privacyStatus,
            Boolean embeddable
    ) {
    }
}