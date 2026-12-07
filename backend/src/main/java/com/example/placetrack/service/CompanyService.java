package com.example.placetrack.service;

import com.example.placetrack.dto.ApiDtos.*;
import com.example.placetrack.exception.ResourceNotFoundException;
import com.example.placetrack.model.entity.Company;
import com.example.placetrack.model.enums.CompanyCategory;
import com.example.placetrack.repository.CompanyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class CompanyService {
    private final CompanyRepository companies;
    public CompanyService(CompanyRepository companies) { this.companies = companies; }
    @Transactional(readOnly = true)
    public List<CompanyView> list() { return companies.findAll().stream().sorted(java.util.Comparator.comparing(Company::getName)).map(this::view).toList(); }
    @Transactional
    public CompanyView create(CompanyRequest request) {
        if (companies.existsByNameIgnoreCase(request.name().trim())) throw new IllegalArgumentException("A company with this name already exists.");
        Company c = new Company(); c.setName(request.name().trim()); c.setSector(request.sector());
        c.setCategory(request.category() == null ? CompanyCategory.NORMAL : request.category());
        c.setWebsite(request.website()); c.setDescription(request.description());
        return view(companies.save(c));
    }
    @Transactional(readOnly = true)
    public CompanyView get(Long id) { return view(companies.findById(id).orElseThrow(() -> new ResourceNotFoundException("Company not found."))); }
    private CompanyView view(Company c) { return new CompanyView(c.getId(), c.getName(), c.getSector(), c.getCategory(), c.getWebsite(), c.getDescription()); }
}
