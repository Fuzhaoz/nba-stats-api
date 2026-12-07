package com.nba.nbastatsapi.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "player_injuries")
@Getter
@Setter
@NoArgsConstructor
public class PlayerInjury {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Link to an existing player
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "player_id",
            nullable = false,
            unique = true
    )
    private Player player;

    // Current availability status
    @Column(nullable = false)
    private String status;

    // Detailed injury or availability report
    @Column(columnDefinition = "TEXT")
    private String description;

    // Estimated return date
    private LocalDate returnDate;

    // Last successful synchronization time
    @Column(nullable = false)
    private Instant updatedAt;
}