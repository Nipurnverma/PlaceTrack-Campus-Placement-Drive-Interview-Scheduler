package com.example.placetrack.controller;

import com.example.placetrack.dto.ApiDtos.*;
import com.example.placetrack.service.CompanyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/companies")
public class CompanyController {
    private final CompanyService service;
    public CompanyController(CompanyService service) { this.service = service; }
    @GetMapping public List<CompanyView> list() { return service.list(); }
    @GetMapping("/{id}") public CompanyView get(@PathVariable Long id) { return service.get(id); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public CompanyView create(@Valid @RequestBody CompanyRequest request) { return service.create(request); }
}
