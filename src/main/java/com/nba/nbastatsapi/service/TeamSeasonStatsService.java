
package com.nba.nbastatsapi.service;

import com.nba.nbastatsapi.dto.TeamSeasonAverageDTO;
import com.nba.nbastatsapi.dto.TeamSeasonAverageResponse;
import com.nba.nbastatsapi.dto.TeamSeasonStatsDTO;
import com.nba.nbastatsapi.entity.Team;
import com.nba.nbastatsapi.entity.TeamSeasonStats;
import com.nba.nbastatsapi.repository.TeamRepository;
import com.nba.nbastatsapi.repository.TeamSeasonStatsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class TeamSeasonStatsService {

    private final RestClient restClient;
    private final SeasonService seasonService;
    private final TeamRepository teamRepository;
    private final TeamSeasonStatsRepository teamSeasonStatsRepository;

    public List<TeamSeasonAverageDTO> getTeamSeasonAverages() {

        int season = seasonService.getCurrentSeason();

        List<TeamSeasonAverageDTO> allAverages = new ArrayList<>();

        Integer cursor = null;

        do {
            Integer currentCursor = cursor;

            TeamSeasonAverageResponse response = restClient.get()
                    .uri(uriBuilder -> {
                        var builder = uriBuilder
                                .path("/team_season_averages/general")
                                .queryParam("season", season)
                                .queryParam("season_type", "regular")
                                .queryParam("type", "base")
                                .queryParam("per_page", 100);

                        if (currentCursor != null) {
                            builder.queryParam("cursor", currentCursor);
                        }

                        return builder.build();
                    })
                    .retrieve()
                    .body(TeamSeasonAverageResponse.class);

            if (response == null || response.getData() == null) {
                throw new IllegalStateException(
                        "Failed to fetch team season averages"
                );
            }

            allAverages.addAll(response.getData());

            cursor = response.getMeta() == null
                    ? null
                    : response.getMeta().getNextCursor();

        } while (cursor != null);

        return allAverages;
    }



    public TeamSeasonStatsDTO getTeamStats(Long teamId, Integer season) {

        Team team = teamRepository.findById(teamId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Team not found: " + teamId
                        )
                );

        TeamSeasonStats stats = teamSeasonStatsRepository
                .findByTeamAndSeasonAndSeasonType(
                        team,
                        season,
                        "regular"
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Team stats not found"
                        )
                );
        List<TeamSeasonStats> allStats =
                teamSeasonStatsRepository.findBySeasonAndSeasonType(
                        season, "regular"
                );

        return toDTO(stats, allStats);
    }

    private TeamSeasonStatsDTO toDTO(
            TeamSeasonStats stats,
            List<TeamSeasonStats> allStats
    ){
        return TeamSeasonStatsDTO.builder()
                .teamId(stats.getTeam().getId())
                .season(stats.getSeason())
                .ppg(stats.getPpg())
                .rpg(stats.getRpg())
                .apg(stats.getApg())
                .fgPct(stats.getFgPct())
                .fg3Pct(stats.getFg3Pct())
                .ftPct(stats.getFtPct())
                .spg(stats.getSpg())
                .bpg(stats.getBpg())
                .turnovers(stats.getTurnovers())
                .plusMinus(stats.getPlusMinus())
                .ppgRank(calculateRank(
                        allStats, stats, TeamSeasonStats::getPpg, true))
                .rpgRank(calculateRank(
                        allStats, stats, TeamSeasonStats::getRpg, true))
                .apgRank(calculateRank(
                        allStats, stats, TeamSeasonStats::getApg, true))

                .fgPctRank(calculateRank(
                        allStats, stats, TeamSeasonStats::getFgPct, true))
                .fg3PctRank(calculateRank(
                        allStats, stats, TeamSeasonStats::getFg3Pct, true))
                .ftPctRank(calculateRank(
                        allStats, stats, TeamSeasonStats::getFtPct, true))

                .spgRank(calculateRank(
                        allStats, stats, TeamSeasonStats::getSpg, true))
                .bpgRank(calculateRank(
                        allStats, stats, TeamSeasonStats::getBpg, true))

                .turnoversRank(calculateRank(
                        allStats, stats, TeamSeasonStats::getTurnovers, false))

                .plusMinusRank(calculateRank(
                        allStats, stats, TeamSeasonStats::getPlusMinus, true))
                .build();
    }

    public int syncTeamSeasonStats() {


        List<TeamSeasonAverageDTO> averages = getTeamSeasonAverages();
        // Check how many records the external API returned
        System.out.println("API returned: " + averages.size());


        int syncedCount = 0;

        for (TeamSeasonAverageDTO average : averages) {

            Integer apiTeamId = average.getTeam().getId();

            Team team = teamRepository
                    .findByTeamIdFromApi(apiTeamId)
                    .orElseThrow(() ->
                            new IllegalStateException(
                                    "Team not found: " + apiTeamId
                            )
                    );

            TeamSeasonStats stats = teamSeasonStatsRepository
                    .findByTeamAndSeasonAndSeasonType(
                            team,
                            average.getSeason(),
                            average.getSeasonType()
                    )
                    .orElseGet(TeamSeasonStats::new);

            stats.setTeam(team);
            stats.setSeason(average.getSeason());
            stats.setSeasonType(average.getSeasonType());

            TeamSeasonAverageDTO.Stats apiStats = average.getStats();

            stats.setWins(apiStats.getW());
            stats.setLosses(apiStats.getL());
            stats.setWinPercentage(apiStats.getWinPercentage());

            stats.setPpg(apiStats.getPts());
            stats.setRpg(apiStats.getReb());
            stats.setApg(apiStats.getAst());
            stats.setSpg(apiStats.getStl());
            stats.setBpg(apiStats.getBlk());
            stats.setTurnovers(apiStats.getTov());

            stats.setOffensiveRpg(apiStats.getOreb());
            stats.setDefensiveRpg(apiStats.getDreb());

            stats.setFgPct(apiStats.getFgPct());
            stats.setFg3Pct(apiStats.getFg3Pct());
            stats.setFtPct(apiStats.getFtPct());
            stats.setPlusMinus(apiStats.getPlusMinus());

            teamSeasonStatsRepository.save(stats);
            syncedCount++;
        }

        return syncedCount;
    }



    private Integer calculateRank(
            List<TeamSeasonStats> allStats,
            TeamSeasonStats target,
            Function<TeamSeasonStats, Double> statExtractor,
            boolean higherIsBetter
    ) {
        Double targetValue = statExtractor.apply(target);

        if (targetValue == null) {
            return null;
        }

        Comparator<Double> comparator = higherIsBetter
                ? Comparator.reverseOrder()
                : Comparator.naturalOrder();

        List<Double> sortedValues = allStats.stream()
                .map(statExtractor)
                .filter(value -> value != null)
                .sorted(comparator)
                .toList();

        return sortedValues.indexOf(targetValue) + 1;
    }

}
