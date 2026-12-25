package com.nba.nbastatsapi.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

// Response returned by the YouTube playlistItems API
@JsonIgnoreProperties(ignoreUnknown = true)
public record YouTubePlaylistResponse(
        String nextPageToken,
        List<PlaylistItem> items
) {

    // Individual video item in the uploads playlist
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PlaylistItem(
            Snippet snippet,
            ContentDetails contentDetails
    ) {
    }

    // Video title and original channel information
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Snippet(
            String title,
            String videoOwnerChannelId
    ) {
    }

    // Video identifier and publication time
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ContentDetails(
            String videoId,
            String videoPublishedAt
    ) {
    }
}