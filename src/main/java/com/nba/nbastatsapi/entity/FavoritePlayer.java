package com.nba.nbastatsapi.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(
        name = "favorite_players",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"user_id", "player_id"}
        )
)
@Getter
@Setter
@NoArgsConstructor
public class FavoritePlayer {

    // Unique identifier of the favorite record
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // User who saved the favorite player
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // Player saved by the user
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    // Time when the player was added to favorites
    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}