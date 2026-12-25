package com.nba.nbastatsapi.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "game_highlights")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GameHighlight {

    @Id
    @Column(name = "game_id", nullable = false, updatable = false)
    private Long gameId;

    @Column(name = "youtube_video_id",
            nullable = false,
            unique = true,
            length = 11)
    private String youtubeVideoId;

    @Column(nullable = false)
    private boolean extended;

    @Column(name = "last_verified_at", nullable = false)
    private Instant lastVerifiedAt;

    // Create a highlight associated with an existing game
    public GameHighlight(
            Long gameId,
            String youtubeVideoId,
            boolean extended,
            Instant lastVerifiedAt
    ) {
        this.gameId = gameId;
        updateVideo(youtubeVideoId, extended, lastVerifiedAt);
    }

    // Replace an existing highlight with a verified video
    public void updateVideo(
            String youtubeVideoId,
            boolean extended,
            Instant verifiedAt
    ) {
        this.youtubeVideoId = youtubeVideoId;
        this.extended = extended;
        this.lastVerifiedAt = verifiedAt;
    }

    // Record the latest successful verification time
    public void markVerified(Instant verifiedAt) {
        this.lastVerifiedAt = verifiedAt;
    }
}