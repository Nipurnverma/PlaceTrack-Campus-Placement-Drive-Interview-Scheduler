package com.example.placetrack.model.entity;

import com.example.placetrack.model.enums.DriveStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "drives")
@Getter @Setter @NoArgsConstructor
public class Drive {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;
    @Column(nullable = false, length = 160)
    private String title;
    @Column(name = "package_lpa", nullable = false, precision = 8, scale = 2)
    private BigDecimal packageLpa;
    @Column(nullable = false, length = 100)
    private String location;
    @Column(nullable = false)
    private LocalDate deadline;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private DriveStatus status = DriveStatus.DRAFT;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private UserAccount createdBy;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
    @OneToMany(mappedBy = "drive", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("roundNo ASC")
    private List<DriveRound> rounds = new ArrayList<>();
    @OneToMany(mappedBy = "drive", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<EligibilityRule> rules = new ArrayList<>();
}
