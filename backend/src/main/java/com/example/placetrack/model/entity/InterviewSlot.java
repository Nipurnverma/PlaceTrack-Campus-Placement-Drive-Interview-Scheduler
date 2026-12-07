package com.example.placetrack.model.entity;

import com.example.placetrack.model.enums.SlotStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "interview_slots")
@Getter @Setter @NoArgsConstructor
public class InterviewSlot {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "application_id", nullable = false)
    private PlacementApplication application;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "round_id", nullable = false)
    private DriveRound round;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "panelist_id", nullable = false)
    private UserAccount panelist;
    @Column(name = "start_at", nullable = false)
    private LocalDateTime startAt;
    @Column(name = "end_at", nullable = false)
    private LocalDateTime endAt;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private SlotStatus status = SlotStatus.SCHEDULED;
    @Column(length = 500)
    private String room;
    @Column(precision = 6, scale = 2)
    private BigDecimal score;
    @Column(length = 2000)
    private String feedback;
}
