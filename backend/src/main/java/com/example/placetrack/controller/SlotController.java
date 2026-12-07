package com.example.placetrack.controller;

import com.example.placetrack.dto.ApiDtos.*;
import com.example.placetrack.model.enums.UserType;
import com.example.placetrack.service.SchedulerService;
import com.example.placetrack.service.UserLookupService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api")
public class SlotController {
    private final SchedulerService scheduler;
    private final UserLookupService users;
    public SlotController(SchedulerService scheduler, UserLookupService users) { this.scheduler = scheduler; this.users = users; }
    @GetMapping("/slots")
    public List<SlotView> slots(@RequestParam(required = false) Long roundId,
                                @RequestParam(required = false) Long studentId,
                                @RequestHeader(value = "X-User-Id", required = false) Long actorId) {
        if (actorId != null && users.user(actorId).getUserType() == UserType.STUDENT && !actorId.equals(studentId))
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN, "Students can only view their own interview slots.");
        return scheduler.listSlots(roundId, studentId);
    }
    @GetMapping("/rounds/{id}/availability")
    public List<AvailabilityView> availability(@PathVariable Long id) { return scheduler.availability(id); }
    @PostMapping("/rounds/{id}/availability") @ResponseStatus(HttpStatus.CREATED)
    public AvailabilityView addAvailability(@PathVariable Long id, @Valid @RequestBody AvailabilityRequest request,
                                            @RequestHeader("X-User-Id") Long actorId) {
        return scheduler.addAvailability(id, request, actorId);
    }
    @PostMapping("/rounds/{id}/schedule")
    public ScheduleResult schedule(@PathVariable Long id, @Valid @RequestBody ScheduleRequest request,
                                   @RequestHeader("X-User-Id") Long actorId) {
        return scheduler.autoSchedule(id, request, actorId);
    }
    @PutMapping("/slots/{id}")
    public SlotView reschedule(@PathVariable Long id, @Valid @RequestBody RescheduleSlotRequest request,
                               @RequestHeader("X-User-Id") Long actorId) { return scheduler.reschedule(id, request, actorId); }
    @PutMapping("/slots/{id}/feedback")
    public SlotView feedback(@PathVariable Long id, @Valid @RequestBody FeedbackRequest request,
                             @RequestHeader("X-User-Id") Long actorId) { return scheduler.feedback(id, request, actorId); }
}
