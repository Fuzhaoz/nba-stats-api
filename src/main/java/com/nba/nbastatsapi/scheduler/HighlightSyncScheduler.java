package com.nba.nbastatsapi.scheduler;

import com.nba.nbastatsapi.service.HighlightSyncService;

import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(
        name = {
                "app.scheduling.enabled",
                "app.highlights.sync-enabled"
        },
        havingValue = "true"
)
public class HighlightSyncScheduler {
    @Value("${app.highlights.backfill-on-startup}")
    private boolean backfillOnStartup;

    @Value("${app.highlights.backfill-max-pages}")
    private int backfillMaxPages;
    private final HighlightSyncService highlightSyncService;

    // Dedicated background worker for highlight synchronisation
    private final ExecutorService executor =
            Executors.newSingleThreadExecutor(r ->
                    new Thread(r, "highlight-sync-worker")
            );

    private final AtomicBoolean running = new AtomicBoolean(false);

    // Synchronise recent completed games every 30 minutes
    @Scheduled(
            cron = "${app.highlights.sync-cron}",
            zone = "America/New_York"
    )
    public void scheduledHighlightSync() {

        submitTask(() -> {

            LocalDate today = LocalDate.now(
                    ZoneId.of("America/New_York")
            );

            highlightSyncService.syncHighlights(
                    today.minusDays(6),
                    today,
                    6
            );
        });
    }

    // Execute a background task without overlapping highlight jobs
    private void submitTask(Runnable task) {

        if (!running.compareAndSet(false, true)) {
            log.info("Highlight worker is busy. Skipping task.");
            return;
        }

        try {
            executor.execute(() -> {

                try {
                    task.run();

                } catch (Exception e) {
                    log.error(
                            "Highlight task failed: {}",
                            e.getClass().getSimpleName()
                    );

                } finally {
                    running.set(false);
                }
            });

        } catch (RejectedExecutionException e) {
            running.set(false);
            log.warn("Highlight worker is shutting down.");
        }
    }

    // Stop the background worker when the application shuts down
    @PreDestroy
    public void shutdown() {
        executor.shutdownNow();
    }

    // Backfill historical highlights after the application is ready
    @EventListener(ApplicationReadyEvent.class)
    public void backfillCurrentSeason() {

        if (!backfillOnStartup) {
            return;
        }

        submitTask(() -> {

            int saved = highlightSyncService.syncCurrentSeason(
                    backfillMaxPages
            );

            log.info(
                    "Season highlight backfill completed. Saved: {}",
                    saved
            );
        });
    }

    // Revalidate previously stored highlights once per day
    @Scheduled(
            cron = "${app.highlights.revalidation-cron}",
            zone = "America/New_York"
    )
    public void scheduledHighlightRevalidation() {
        submitTask(highlightSyncService::revalidateHighlights);
    }
}