package com.example.placetrack.controller;

import com.example.placetrack.dto.ApiDtos.DashboardView;
import com.example.placetrack.service.DashboardService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final DashboardService service;
    public DashboardController(DashboardService service) { this.service = service; }
    @GetMapping public DashboardView student(@RequestParam Long studentId,
            @RequestHeader(value = "X-User-Id", required = false) Long actorId) {
        if (actorId != null && !actorId.equals(studentId)) throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.FORBIDDEN, "Dashboard user must match active user.");
        return service.studentDashboard(studentId);
    }
}
