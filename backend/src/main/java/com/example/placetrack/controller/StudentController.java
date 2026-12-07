package com.example.placetrack.controller;

import com.example.placetrack.dto.ApiDtos.*;
import com.example.placetrack.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/students")
public class StudentController {
    private final StudentService service;
    public StudentController(StudentService service) { this.service = service; }
    @GetMapping("/{id}") public StudentProfileView get(@PathVariable Long id) { return service.get(id); }
    @PutMapping("/{id}") public StudentProfileView update(@PathVariable Long id, @Valid @RequestBody StudentProfileRequest request,
                                                            @RequestHeader("X-User-Id") Long actorId) {
        return service.update(id, request, actorId);
    }
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public StudentImportResult importCsv(@RequestPart("file") MultipartFile file, @RequestHeader("X-User-Id") Long actorId) {
        return service.importCsv(file, actorId);
    }
}
