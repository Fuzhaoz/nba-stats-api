package com.nba.nbastatsapi.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(
        name = "favorite_teams",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"user_id", "team_id"}
        )
)
@Getter
@Setter
@NoArgsConstructor
public class FavoriteTeam {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // User who saved the favorite team
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // Team saved by the user
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    // Time when the team was added to favorites
    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}