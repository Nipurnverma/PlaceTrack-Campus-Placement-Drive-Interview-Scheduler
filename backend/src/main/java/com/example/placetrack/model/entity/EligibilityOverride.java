package com.example.placetrack.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name = "eligibility_overrides", uniqueConstraints = @UniqueConstraint(name = "uk_override_drive_student", columnNames = {"drive_id", "student_id"}))
@Getter @Setter @NoArgsConstructor
public class EligibilityOverride {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "drive_id", nullable = false)
    private Drive drive;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "student_id", nullable = false)
    private UserAccount student;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "created_by", nullable = false)
    private UserAccount createdBy;
    @Column(nullable = false, length = 1000)
    private String note;
    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
