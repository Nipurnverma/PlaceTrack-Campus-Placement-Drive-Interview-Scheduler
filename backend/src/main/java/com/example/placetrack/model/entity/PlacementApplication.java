package com.example.placetrack.model.entity;

import com.example.placetrack.model.enums.ApplicationStage;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "applications", uniqueConstraints = @UniqueConstraint(name = "uk_application_drive_student", columnNames = {"drive_id", "student_id"}))
@Getter @Setter @NoArgsConstructor
public class PlacementApplication {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "drive_id", nullable = false)
    private Drive drive;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private UserAccount student;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "current_round_id")
    private DriveRound currentRound;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24)
    private ApplicationStage stage = ApplicationStage.APPLIED;
    @Column(name = "offered_package", precision = 8, scale = 2)
    private BigDecimal offeredPackage;
    @Column(name = "applied_at", nullable = false)
    private LocalDateTime appliedAt = LocalDateTime.now();
    @Column(length = 2000)
    private String remarks;
    @Lob @Column(name = "eligibility_snapshot")
    private String eligibilitySnapshot;
}
