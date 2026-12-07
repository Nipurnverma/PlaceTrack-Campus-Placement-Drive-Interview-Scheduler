package com.example.placetrack.model.entity;

import com.example.placetrack.model.enums.PlacedStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "student_profiles", uniqueConstraints = @UniqueConstraint(name = "uk_student_roll_no", columnNames = "roll_no"))
@Getter @Setter @NoArgsConstructor
public class StudentProfile {
    @Id
    private Long userId;
    @MapsId
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private UserAccount user;
    @Column(name = "roll_no", nullable = false, length = 40)
    private String rollNo;
    @Column(nullable = false, length = 30)
    private String branch;
    @Column(nullable = false)
private Double cgpa;
    @Column(name = "graduation_year", nullable = false)
    private Integer graduationYear;
    @Column(name = "active_backlogs", nullable = false)
    private Integer activeBacklogs = 0;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "student_skills", joinColumns = @JoinColumn(name = "student_id"))
    @Column(name = "skill", length = 60)
    private Set<String> skills = new HashSet<>();
    @Enumerated(EnumType.STRING) @Column(name = "placed_status", nullable = false, length = 20)
    private PlacedStatus placedStatus = PlacedStatus.UNPLACED;
    @Column(name = "highest_package", precision = 8, scale = 2)
    private BigDecimal highestPackage = BigDecimal.ZERO;
}
