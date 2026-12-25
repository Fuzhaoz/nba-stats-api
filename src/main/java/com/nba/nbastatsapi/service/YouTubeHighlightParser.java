package com.nba.nbastatsapi.service;

import com.nba.nbastatsapi.dto.YouTubePlaylistResponse;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class YouTubeHighlightParser {

    private static final String NBA_CHANNEL_ID =
            "UCWJ2lWNubArHWmf3FIHbfcQ";

    private static final Pattern MATCHUP_PATTERN =
            Pattern.compile(
                    "^(EXTENDED:\\s*)?(.+?)\\s+at\\s+(.+)$",
                    Pattern.CASE_INSENSITIVE
            );

    private static final Pattern VIDEO_ID_PATTERN =
            Pattern.compile("^[A-Za-z0-9_-]{11}$");

    private static final DateTimeFormatter DATE_FORMATTER =
            new DateTimeFormatterBuilder()
                    .parseCaseInsensitive()
                    .appendPattern("MMMM d, uuuu")
                    .toFormatter(Locale.ENGLISH)
                    .withResolverStyle(ResolverStyle.STRICT);

    // Extract game information from an official NBA highlight video
    public Optional<HighlightCandidate> parse(
            YouTubePlaylistResponse.PlaylistItem item
    ) {

        if (item == null ||
                item.snippet() == null ||
                item.contentDetails() == null) {

            return Optional.empty();
        }

        String title = item.snippet().title();
        String videoId = item.contentDetails().videoId();
        String channelId = item.snippet().videoOwnerChannelId();

        // Accept videos only from the official NBA channel
        if (!NBA_CHANNEL_ID.equals(channelId)) {
            return Optional.empty();
        }

        // Validate the title and YouTube video identifier
        if (title == null ||
                videoId == null ||
                !VIDEO_ID_PATTERN.matcher(videoId).matches()) {

            return Optional.empty();
        }

        // Separate the matchup, highlight type and game date
        String[] parts = title.strip().split("\\s*\\|\\s*", -1);

        if (parts.length < 3) {
            return Optional.empty();
        }

        // Accept full game highlights only
        if (!parts[parts.length - 2]
                .equalsIgnoreCase("FULL GAME HIGHLIGHTS")) {

            return Optional.empty();
        }

        // Extract the away and home teams
        Matcher matcher = MATCHUP_PATTERN.matcher(parts[0]);

        if (!matcher.matches()) {
            return Optional.empty();
        }

        try {
            LocalDate gameDate = LocalDate.parse(
                    parts[parts.length - 1],
                    DATE_FORMATTER
            );

            boolean extended = matcher.group(1) != null;

            String awayTeam = normalizeTeamName(matcher.group(2));
            String homeTeam = normalizeTeamName(matcher.group(3));

            return Optional.of(new HighlightCandidate(
                    videoId,
                    gameDate,
                    awayTeam,
                    homeTeam,
                    extended
            ));

        } catch (DateTimeParseException e) {
            return Optional.empty();
        }
    }

    // Normalize team names for consistent matching
    public String normalizeTeamName(String name) {
        return name.strip()
                .replaceAll("\\s+", " ")
                .toUpperCase(Locale.ROOT);
    }

    // Represent a valid highlight candidate
    public record HighlightCandidate(
            String videoId,
            LocalDate gameDate,
            String awayTeam,
            String homeTeam,
            boolean extended
    ) {
    }
}