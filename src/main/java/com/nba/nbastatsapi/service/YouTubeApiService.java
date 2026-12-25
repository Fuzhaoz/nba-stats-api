package com.nba.nbastatsapi.service;

import com.nba.nbastatsapi.dto.YouTubePlaylistResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import com.nba.nbastatsapi.dto.YouTubeVideoResponse;
import java.util.List;

@Service
public class YouTubeApiService {

    private final RestClient restClient;
    private final String apiKey;
    private final String uploadsPlaylistId;

    // Configure a dedicated HTTP client for the YouTube API
    public YouTubeApiService(
            @Value("${youtube.api.base-url}") String baseUrl,
            @Value("${youtube.api.key}") String apiKey,
            @Value("${youtube.api.uploads-playlist-id}") String uploadsPlaylistId
    ) {
        this.apiKey = apiKey;
        this.uploadsPlaylistId = uploadsPlaylistId;

        SimpleClientHttpRequestFactory requestFactory =
                new SimpleClientHttpRequestFactory();

        requestFactory.setConnectTimeout(5000);
        requestFactory.setReadTimeout(10000);

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .defaultHeader("X-Goog-Api-Key", apiKey)
                .build();
    }

    // Check whether the YouTube API key is configured
    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    // Retrieve one page of videos from the NBA uploads playlist
    public YouTubePlaylistResponse fetchUploadsPage(String pageToken) {

        if (!isConfigured()) {
            throw new IllegalStateException(
                    "YouTube API key is not configured"
            );
        }

        YouTubePlaylistResponse response = restClient.get()
                .uri(uriBuilder -> {
                    uriBuilder.path("/playlistItems")
                            .queryParam("part", "snippet,contentDetails")
                            .queryParam("playlistId", uploadsPlaylistId)
                            .queryParam("maxResults", 50);

                    if (pageToken != null && !pageToken.isBlank()) {
                        return uriBuilder
                                .queryParam("pageToken", "{token}")
                                .build(pageToken);
                    }

                    return uriBuilder.build();
                })
                .retrieve()
                .body(YouTubePlaylistResponse.class);

        if (response == null) {
            throw new IllegalStateException(
                    "Empty response from YouTube API"
            );
        }

        return response;
    }

    // Retrieve video details and embedding permissions in batches
    public YouTubeVideoResponse fetchVideos(List<String> videoIds) {

        if (!isConfigured()) {
            throw new IllegalStateException(
                    "YouTube API key is not configured"
            );
        }

        if (videoIds == null || videoIds.isEmpty()) {
            return new YouTubeVideoResponse(List.of());
        }

        if (videoIds.size() > 50) {
            throw new IllegalArgumentException(
                    "A maximum of 50 video IDs is allowed"
            );
        }

        YouTubeVideoResponse response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/videos")
                        .queryParam("part", "snippet,status")
                        .queryParam("id", String.join(",", videoIds))
                        .build()
                )
                .retrieve()
                .body(YouTubeVideoResponse.class);

        if (response == null || response.items() == null) {
            throw new IllegalStateException(
                    "Invalid video response from YouTube API"
            );
        }

        return response;
    }
}