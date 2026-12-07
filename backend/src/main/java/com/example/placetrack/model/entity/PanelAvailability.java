package com.example.placetrack.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name = "panel_availability")
@Getter @Setter @NoArgsConstructor
public class PanelAvailability {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "round_id", nullable = false)
    private DriveRound round;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "panelist_id", nullable = false)
    private UserAccount panelist;
    @Column(name = "available_from", nullable = false)
    private LocalDateTime availableFrom;
    @Column(name = "available_to", nullable = false)
    private LocalDateTime availableTo;
}
