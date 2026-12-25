package com.nba.nbastatsapi.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;

@Component
@Profile("dev")
@ConditionalOnProperty(
        name = "app.highlights.manual-sync-enabled",
        havingValue = "true"
)
@RequiredArgsConstructor
@Slf4j
public class HighlightManualSyncRunner implements ApplicationRunner {

    private final HighlightSyncService highlightSyncService;

    // Execute a local highlight synchronisation after startup
    @Override
    public void run(ApplicationArguments args) {

        LocalDate today = LocalDate.now(
                ZoneId.of("America/New_York")
        );

        LocalDate fromDate = today.minusDays(6);

        log.info(
                "Starting manual highlight sync: {} to {}",
                fromDate,
                today
        );

        int saved = highlightSyncService.syncHighlights(
                fromDate,
                today,
                6
        );

        log.info("Manual highlight sync completed. Saved: {}", saved);
    }
}