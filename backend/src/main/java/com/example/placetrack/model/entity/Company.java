package com.example.placetrack.model.entity;

import com.example.placetrack.model.enums.CompanyCategory;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "companies", uniqueConstraints = @UniqueConstraint(name = "uk_company_name", columnNames = "name"))
@Getter @Setter @NoArgsConstructor
public class Company {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 120)
    private String name;
    @Column(length = 100)
    private String sector;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private CompanyCategory category = CompanyCategory.NORMAL;
    @Column(length = 255)
    private String website;
    @Column(length = 1000)
    private String description;
}
