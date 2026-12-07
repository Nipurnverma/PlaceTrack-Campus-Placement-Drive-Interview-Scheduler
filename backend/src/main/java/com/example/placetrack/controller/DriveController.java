package com.example.placetrack.controller;

import com.example.placetrack.dto.ApiDtos.*;
import com.example.placetrack.model.enums.DriveStatus;
import com.example.placetrack.service.DriveService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/drives")
public class DriveController {
    private final DriveService service;
    public DriveController(DriveService service) { this.service = service; }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public DriveView create(@Valid @RequestBody DriveRequest request, @RequestHeader("X-User-Id") Long actorId) {
        return service.create(request, actorId);
    }
    @PostMapping("/eligibility-preview")
    public EligibilityResponse preview(@Valid @RequestBody DriveRequest request) { return service.preview(request); }
    @GetMapping
    public List<DriveView> list(@RequestParam(required = false) DriveStatus status,
                                @RequestParam(required = false) Long eligibleFor) { return service.list(status, eligibleFor); }
    @GetMapping("/{id}")
    public DriveView get(@PathVariable Long id, @RequestParam(required = false) Long studentId) { return service.get(id, studentId); }
    @PutMapping("/{id}/approve")
    public DriveView approve(@PathVariable Long id, @Valid @RequestBody ApproveRequest request,
                             @RequestHeader("X-User-Id") Long actorId) { return service.approve(id, request, actorId); }
    @GetMapping("/{id}/eligibility")
    public EligibilityResponse eligibility(@PathVariable Long id) { return service.eligibility(id); }
    @PostMapping("/{id}/overrides") @ResponseStatus(HttpStatus.CREATED)
    public void override(@PathVariable Long id, @Valid @RequestBody OverrideRequest request,
                         @RequestHeader("X-User-Id") Long actorId) { service.grantOverride(id, request, actorId); }
}
