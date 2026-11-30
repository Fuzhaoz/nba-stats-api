
package com.nba.nbastatsapi.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nba.nbastatsapi.dto.NbaPlayerData;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import java.text.Normalizer;
import java.util.Locale;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class NbaPlayerLookupService {

    private final Map<String, List<NbaPlayerData>> playersByName;
    // Map alternative player names to official NBA names
    private static final Map<String, String> PLAYER_NAME_ALIASES =
            Map.ofEntries(
                    Map.entry("jimmy butler", "jimmy butler iii"),
                    Map.entry("bobby portis", "bobby portis jr"),
                    Map.entry("nicolas claxton", "nic claxton"),
                    Map.entry("craig porter", "craig porter jr"),
                    Map.entry("carlton carrington", "bub carrington"),
                    Map.entry("alexandre sarr", "alex sarr"),
                    Map.entry("david jones", "david jones garcia"),
                    Map.entry("airious bailey", "ace bailey"),
                    Map.entry("hansen yang", "yang hansen"),
                    Map.entry("morez johnson", "morez johnson jr"),
                    Map.entry("labaron philon", "labaron philon jr")
            );

    public NbaPlayerLookupService() throws IOException {

        // Create an ObjectMapper for reading the local JSON dataset
        ObjectMapper objectMapper = new ObjectMapper();

        // Load the NBA player dataset from the classpath
        ClassPathResource resource =
                new ClassPathResource("data/nba-players.json");

        List<NbaPlayerData> players;

        try (var inputStream = resource.getInputStream()) {
            players = objectMapper.readValue(
                    inputStream,
                    new TypeReference<List<NbaPlayerData>>() {}
            );
        }

        // Build a name-based lookup index for faster searches
        playersByName = players.stream()
                .collect(Collectors.groupingBy(
                        player -> normalize(player.fullName())
                ));
    }

    public Integer findNbaPlayerId(
            String firstName,
            String lastName
    ) {
        if (firstName == null || lastName == null) {
            return null;
        }

        String fullName = normalize(firstName + " " + lastName);

        List<NbaPlayerData> matches = playersByName.get(fullName);

        // Try an alternative name when no exact match is found
        if (matches == null) {
            String alias = PLAYER_NAME_ALIASES.get(fullName);

            if (alias != null) {
                matches = playersByName.get(alias);
            }
        }

        // Avoid assigning an incorrect ID when names are ambiguous
        if (matches == null || matches.size() != 1) {
            return null;
        }

        return matches.get(0).nbaPlayerId();
    }

    private String normalize(String name) {
        if (name == null) {
            return "";
        }

        String normalized = Normalizer.normalize(
                name,
                Normalizer.Form.NFD
        );

        return normalized
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[.'’]", "")
                .trim()
                .replaceAll("\\s+", " ");
    }
}
