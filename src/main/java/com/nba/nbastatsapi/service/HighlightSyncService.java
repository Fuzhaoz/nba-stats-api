package com.nba.nbastatsapi.service;

import com.nba.nbastatsapi.dto.YouTubePlaylistResponse;
import com.nba.nbastatsapi.dto.YouTubeVideoResponse;
import com.nba.nbastatsapi.entity.Game;
import com.nba.nbastatsapi.entity.GameHighlight;
import com.nba.nbastatsapi.repository.GameRepository;
import com.nba.nbastatsapi.repository.GameHighlightRepository;
import com.nba.nbastatsapi.service.GameHighlightMatcher.GameKey;
import com.nba.nbastatsapi.service.YouTubeHighlightParser.HighlightCandidate;
import org.springframework.data.domain.PageRequest;
import java.time.temporal.ChronoUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class HighlightSyncService {

    private static final String NBA_CHANNEL_ID =
            "UCWJ2lWNubArHWmf3FIHbfcQ";

    private static final int VIDEO_BATCH_SIZE = 50;

    private final YouTubeApiService youTubeApiService;
    private final YouTubeHighlightParser highlightParser;
    private final GameHighlightMatcher highlightMatcher;
    private final GameRepository gameRepository;
    private final GameHighlightRepository highlightRepository;
    private final SeasonService seasonService;
    // Synchronise highlights for completed games within a date range
    public synchronized int syncHighlights(
            LocalDate fromDate,
            LocalDate toDate,
            int maxPages
    ) {

        if (fromDate.isAfter(toDate) || maxPages <= 0) {
            throw new IllegalArgumentException(
                    "Invalid highlight sync parameters"
            );
        }

        if (!youTubeApiService.isConfigured()) {
            log.info("YouTube API key not configured. Skipping sync.");
            return 0;
        }

        List<Game> games = gameRepository.findFinalGamesWithTeams(
                fromDate.toString(),
                toDate.toString()
        );

        if (games.isEmpty()) {
            return 0;
        }

        Map<GameKey, List<Long>> gameIndex =
                highlightMatcher.buildGameIndex(games);

        Map<String, MatchedHighlight> candidates =
                collectCandidates(gameIndex, maxPages);

        Map<Long, HighlightCandidate> verifiedHighlights =
                verifyCandidates(candidates);

        int saved = saveHighlights(verifiedHighlights);

        log.info(
                "Highlight sync completed. Games: {}, Candidates: {}, Saved: {}",
                games.size(),
                candidates.size(),
                saved
        );

        return saved;
    }

    // Retrieve playlist pages and match videos to completed games
    private Map<String, MatchedHighlight> collectCandidates(
            Map<GameKey, List<Long>> gameIndex,
            int maxPages
    ) {

        Map<String, MatchedHighlight> candidates =
                new LinkedHashMap<>();

        String pageToken = null;

        for (int page = 0; page < maxPages; page++) {

            YouTubePlaylistResponse response =
                    youTubeApiService.fetchUploadsPage(pageToken);

            if (response.items() == null) {
                throw new IllegalStateException(
                        "Invalid YouTube playlist response"
                );
            }

            for (var item : response.items()) {

                highlightParser.parse(item).ifPresent(candidate -> {

                    highlightMatcher.findMatchingGameId(
                            candidate,
                            gameIndex
                    ).ifPresent(gameId -> {

                        candidates.putIfAbsent(
                                candidate.videoId(),
                                new MatchedHighlight(gameId, candidate)
                        );
                    });
                });
            }

            String nextPageToken = response.nextPageToken();

            if (nextPageToken == null || nextPageToken.isBlank()) {
                break;
            }

            if (nextPageToken.equals(pageToken)) {
                throw new IllegalStateException(
                        "Repeated YouTube page token"
                );
            }

            pageToken = nextPageToken;
        }

        return candidates;
    }

    // Verify video permissions and select the preferred highlight
    private Map<Long, HighlightCandidate> verifyCandidates(
            Map<String, MatchedHighlight> candidates
    ) {

        Map<Long, HighlightCandidate> verified = new HashMap<>();

        List<String> videoIds =
                new ArrayList<>(candidates.keySet());

        for (int i = 0; i < videoIds.size(); i += VIDEO_BATCH_SIZE) {

            List<String> batch = videoIds.subList(
                    i,
                    Math.min(i + VIDEO_BATCH_SIZE, videoIds.size())
            );

            YouTubeVideoResponse response =
                    youTubeApiService.fetchVideos(batch);

            for (var video : response.items()) {

                if (video == null ||
                        video.snippet() == null ||
                        video.status() == null) {
                    continue;
                }

                if (!NBA_CHANNEL_ID.equals(video.snippet().channelId()) ||
                        !"public".equals(video.status().privacyStatus()) ||
                        !Boolean.TRUE.equals(video.status().embeddable())) {

                    continue;
                }

                MatchedHighlight matched = candidates.get(video.id());

                if (matched == null) {
                    continue;
                }

                // Parse the latest video title before saving
                var currentItem = new YouTubePlaylistResponse.PlaylistItem(
                        new YouTubePlaylistResponse.Snippet(
                                video.snippet().title(),
                                video.snippet().channelId()
                        ),
                        new YouTubePlaylistResponse.ContentDetails(
                                video.id(),
                                null
                        )
                );

                var current = highlightParser.parse(currentItem);

                if (current.isEmpty()) {
                    continue;
                }

                HighlightCandidate candidate = current.get();
                HighlightCandidate original = matched.candidate();

                // Ensure the video still matches the same game
                if (!candidate.gameDate().equals(original.gameDate()) ||
                        !candidate.awayTeam().equals(original.awayTeam()) ||
                        !candidate.homeTeam().equals(original.homeTeam())) {

                    continue;
                }

                verified.merge(
                        matched.gameId(),
                        candidate,
                        this::preferStandard
                );
            }
        }

        return verified;
    }

    // Prefer standard highlights over extended highlights
    private HighlightCandidate preferStandard(
            HighlightCandidate existing,
            HighlightCandidate incoming
    ) {

        if (existing.extended() && !incoming.extended()) {
            return incoming;
        }

        return existing;
    }

    // Insert new highlights or update existing records
    private int saveHighlights(
            Map<Long, HighlightCandidate> verifiedHighlights
    ) {

        Map<Long, GameHighlight> existingHighlights = new HashMap<>();

        highlightRepository.findAllById(
                verifiedHighlights.keySet()
        ).forEach(highlight ->
                existingHighlights.put(highlight.getGameId(), highlight)
        );

        List<GameHighlight> highlightsToSave = new ArrayList<>();

        Instant now = Instant.now();

        for (var entry : verifiedHighlights.entrySet()) {

            Long gameId = entry.getKey();
            HighlightCandidate candidate = entry.getValue();

            GameHighlight existing = existingHighlights.get(gameId);

            if (existing == null) {

                highlightsToSave.add(new GameHighlight(
                        gameId,
                        candidate.videoId(),
                        candidate.extended(),
                        now
                ));

            } else if (
                    existing.getYoutubeVideoId().equals(candidate.videoId()) ||
                            (existing.isExtended() && !candidate.extended())
            ) {

                existing.updateVideo(
                        candidate.videoId(),
                        candidate.extended(),
                        now
                );

                highlightsToSave.add(existing);
            }
        }

        highlightRepository.saveAll(highlightsToSave);

        return highlightsToSave.size();
    }

    // Associate a parsed highlight with its matching game
    private record MatchedHighlight(
            Long gameId,
            HighlightCandidate candidate
    ) {
    }

    // Backfill highlights for all completed games in the current season
    public int syncCurrentSeason(int maxPages) {

        int season = seasonService.getCurrentSeason();

        var firstGameDate = gameRepository.findFirstFinalGameDate(season);

        if (firstGameDate.isEmpty()) {
            log.info("No completed games found for season {}", season);
            return 0;
        }

        LocalDate fromDate = LocalDate.parse(firstGameDate.get());
        LocalDate toDate = seasonService.getNbaToday();

        log.info(
                "Starting season highlight backfill: {} to {}",
                fromDate,
                toDate
        );

        return syncHighlights(fromDate, toDate, maxPages);
    }

    // Revalidate stored highlights in batches
    public synchronized void revalidateHighlights() {

        Instant cutoff = Instant.now().minus(7, ChronoUnit.DAYS);

        int verifiedCount = 0;
        int removedCount = 0;

        try {

            if (!youTubeApiService.isConfigured()) {
                log.warn("YouTube API key not configured. Skipping verification.");
                return;
            }

            // Process a maximum of 2,000 highlights per run
            for (int batchIndex = 0; batchIndex < 40; batchIndex++) {

                List<GameHighlight> batch =
                        highlightRepository
                                .findByLastVerifiedAtBeforeOrderByLastVerifiedAtAsc(
                                        cutoff,
                                        PageRequest.of(0, VIDEO_BATCH_SIZE)
                                );

                if (batch.isEmpty()) {
                    break;
                }

                Map<String, MatchedHighlight> candidates =
                        buildVerificationCandidates(batch);

                Map<Long, HighlightCandidate> verified =
                        verifyCandidates(candidates);

                List<GameHighlight> validHighlights = new ArrayList<>();
                List<GameHighlight> invalidHighlights = new ArrayList<>();

                Instant now = Instant.now();

                for (GameHighlight highlight : batch) {

                    HighlightCandidate candidate =
                            verified.get(highlight.getGameId());

                    if (candidate != null &&
                            highlight.getYoutubeVideoId().equals(candidate.videoId())) {

                        highlight.updateVideo(
                                candidate.videoId(),
                                candidate.extended(),
                                now
                        );

                        validHighlights.add(highlight);

                    } else {
                        invalidHighlights.add(highlight);
                    }
                }

                highlightRepository.saveAll(validHighlights);
                highlightRepository.deleteAll(invalidHighlights);

                verifiedCount += validHighlights.size();
                removedCount += invalidHighlights.size();
            }

        } finally {

            int expiredCount = highlightRepository.deleteExpiredHighlights(
                    Instant.now().minus(29, ChronoUnit.DAYS)
            );

            log.info(
                    "Highlight revalidation finished. Verified: {}, Removed: {}, Expired: {}",
                    verifiedCount,
                    removedCount,
                    expiredCount
            );
        }
    }
    // Rebuild expected video information from stored games
    private Map<String, MatchedHighlight> buildVerificationCandidates(
            List<GameHighlight> highlights
    ) {

        List<Long> gameIds = highlights.stream()
                .map(GameHighlight::getGameId)
                .toList();

        List<Game> games =
                gameRepository.findFinalGamesWithTeamsByIds(gameIds);

        Map<Long, Game> gameMap = new HashMap<>();

        for (Game game : games) {
            gameMap.put(game.getId(), game);
        }

        Map<String, MatchedHighlight> candidates = new LinkedHashMap<>();

        for (GameHighlight highlight : highlights) {

            Game game = gameMap.get(highlight.getGameId());

            if (game == null) {
                continue;
            }

            HighlightCandidate candidate = new HighlightCandidate(
                    highlight.getYoutubeVideoId(),
                    LocalDate.parse(game.getDate()),
                    highlightParser.normalizeTeamName(
                            game.getVisitorTeam().getName()
                    ),
                    highlightParser.normalizeTeamName(
                            game.getHomeTeam().getName()
                    ),
                    highlight.isExtended()
            );

            candidates.put(
                    candidate.videoId(),
                    new MatchedHighlight(game.getId(), candidate)
            );
        }

        return candidates;
    }
}