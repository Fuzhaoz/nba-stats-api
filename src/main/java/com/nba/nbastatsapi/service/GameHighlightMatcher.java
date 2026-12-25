package com.nba.nbastatsapi.service;

import com.nba.nbastatsapi.entity.Game;
import com.nba.nbastatsapi.service.YouTubeHighlightParser.HighlightCandidate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class GameHighlightMatcher {

    private final YouTubeHighlightParser highlightParser;

    // Build a lookup index for completed games
    public Map<GameKey, List<Long>> buildGameIndex(List<Game> games) {

        Map<GameKey, List<Long>> gameIndex = new HashMap<>();

        for (Game game : games) {

            GameKey key = new GameKey(
                    game.getDate(),
                    highlightParser.normalizeTeamName(
                            game.getVisitorTeam().getName()
                    ),
                    highlightParser.normalizeTeamName(
                            game.getHomeTeam().getName()
                    )
            );

            gameIndex.computeIfAbsent(
                    key,
                    ignored -> new ArrayList<>()
            ).add(game.getId());
        }

        return gameIndex;
    }

    // Find the unique game that matches a highlight
    public Optional<Long> findMatchingGameId(
            HighlightCandidate candidate,
            Map<GameKey, List<Long>> gameIndex
    ) {

        GameKey key = new GameKey(
                candidate.gameDate().toString(),
                candidate.awayTeam(),
                candidate.homeTeam()
        );

        List<Long> matchingIds = gameIndex.get(key);

        // Reject missing or ambiguous matches
        if (matchingIds == null || matchingIds.size() != 1) {
            return Optional.empty();
        }

        return Optional.of(matchingIds.get(0));
    }

    // Composite key used to identify a game
    public record GameKey(
            String gameDate,
            String awayTeam,
            String homeTeam
    ) {
    }
}