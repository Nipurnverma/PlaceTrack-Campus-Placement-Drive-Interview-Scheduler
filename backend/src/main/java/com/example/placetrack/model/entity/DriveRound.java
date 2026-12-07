package com.example.placetrack.model.entity;

import com.example.placetrack.model.enums.RoundType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "drive_rounds", uniqueConstraints = @UniqueConstraint(name = "uk_drive_round_no", columnNames = {"drive_id", "round_no"}))
@Getter @Setter @NoArgsConstructor
public class DriveRound {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "drive_id", nullable = false)
    private Drive drive;
    @Column(name = "round_no", nullable = false)
    private Integer roundNo;
    @Column(nullable = false, length = 80)
    private String name;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private RoundType type;
    @Column(name = "duration_min", nullable = false)
    private Integer durationMin = 20;
}
