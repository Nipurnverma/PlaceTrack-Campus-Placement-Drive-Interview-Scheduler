package com.example.placetrack.model.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "eligibility_rules")
@Getter @Setter @NoArgsConstructor
public class EligibilityRule {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "drive_id", nullable = false)
    private Drive drive;
    @Column(nullable = false, length = 40)
    private String field;
    @Column(nullable = false, length = 20)
    private String operator;
    @Column(nullable = false, length = 500)
    private String value;
    @Column(nullable = false)
    private boolean required = true;
}
