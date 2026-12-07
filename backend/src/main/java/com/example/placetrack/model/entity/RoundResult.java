package com.example.placetrack.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "round_results", uniqueConstraints = @UniqueConstraint(name = "uk_result_application_round", columnNames = {"application_id", "round_id"}))
@Getter @Setter @NoArgsConstructor
public class RoundResult {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "application_id", nullable = false)
    private PlacementApplication application;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "round_id", nullable = false)
    private DriveRound round;
    @Column(precision = 6, scale = 2)
    private BigDecimal score;
    @Column(length = 20)
    private String decision;
    @Column(name = "offered_package", precision = 8, scale = 2)
    private BigDecimal offeredPackage;
    @Column(length = 1000)
    private String remarks;
    @Column(nullable = false)
    private boolean published = false;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
