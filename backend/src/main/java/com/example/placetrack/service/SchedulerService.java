package com.example.placetrack.service;

import com.example.placetrack.dto.ApiDtos.*;
import com.example.placetrack.exception.ResourceNotFoundException;
import com.example.placetrack.model.entity.*;
import com.example.placetrack.model.enums.*;
import com.example.placetrack.repository.*;
import com.example.placetrack.websocket.PlacementEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;

@Service
public class SchedulerService {
    private final DriveRoundRepository rounds;
    private final PanelAvailabilityRepository availabilities;
    private final PlacementApplicationRepository applications;
    private final InterviewSlotRepository slots;
    private final UserLookupService users;
    private final UserAccountRepository userRepository;
    private final ViewMapper views;
    private final AuditService audit;
    private final PlacementEventPublisher events;

    public SchedulerService(DriveRoundRepository rounds, PanelAvailabilityRepository availabilities,
                            PlacementApplicationRepository applications, InterviewSlotRepository slots,
                            UserLookupService users, UserAccountRepository userRepository, ViewMapper views,
                            AuditService audit, PlacementEventPublisher events) {
        this.rounds = rounds; this.availabilities = availabilities; this.applications = applications;
        this.slots = slots; this.users = users; this.userRepository = userRepository; this.views = views;
        this.audit = audit; this.events = events;
    }

    @Transactional
    public AvailabilityView addAvailability(Long roundId, AvailabilityRequest request, Long actorId) {
        UserAccount actor = users.requireType(actorId, UserType.RECRUITER);
        DriveRound round = findRound(roundId);
        UserAccount panelist = users.user(request.panelistId());
        if (panelist.getUserType() == UserType.STUDENT) throw new IllegalArgumentException("A student cannot be added as a panelist.");
        if (!request.availableFrom().isBefore(request.availableTo())) throw new IllegalArgumentException("Availability end must be after start.");
        PanelAvailability a = new PanelAvailability(); a.setRound(round); a.setPanelist(panelist);
        a.setAvailableFrom(request.availableFrom()); a.setAvailableTo(request.availableTo());
        a = availabilities.save(a);
        audit.record(actor, "PANEL_AVAILABILITY_ADDED", "ROUND", roundId,
                panelist.getFullName() + " available from " + request.availableFrom() + " to " + request.availableTo());
        return toAvailabilityView(a);
    }

    @Transactional(readOnly = true)
    public List<AvailabilityView> availability(Long roundId) {
        findRound(roundId);
        return availabilities.findByRoundIdOrderByAvailableFrom(roundId).stream().map(this::toAvailabilityView).toList();
    }

    @Transactional
    public ScheduleResult autoSchedule(Long roundId, ScheduleRequest request, Long actorId) {
        UserAccount actor = users.requireType(actorId, UserType.RECRUITER);
        DriveRound round = findRound(roundId);
        if (request.endDate().isBefore(request.startDate())) throw new IllegalArgumentException("End date must be on or after start date.");
        LocalTime allowedStart = LocalTime.parse(request.startTime());
        LocalTime allowedEnd = LocalTime.parse(request.endTime());
        if (!allowedStart.isBefore(allowedEnd)) throw new IllegalArgumentException("Schedule end time must be after start time.");
        List<PlacementApplication> candidates = applications.findByDriveIdOrderByAppliedAtAsc(round.getDrive().getId()).stream()
                .filter(a -> Objects.equals(a.getCurrentRound() == null ? null : a.getCurrentRound().getId(), roundId))
                .filter(a -> a.getStage() == ApplicationStage.IN_ROUND || a.getStage() == ApplicationStage.SHORTLISTED)
                .filter(a -> slots.findForApplication(a.getId(), SlotStatus.SCHEDULED).isEmpty())
                .toList();
        List<PanelAvailability> windows = availabilities.findByRoundIdOrderByAvailableFrom(roundId).stream()
                .filter(w -> !w.getAvailableTo().toLocalDate().isBefore(request.startDate())
                        && !w.getAvailableFrom().toLocalDate().isAfter(request.endDate())).toList();
        if (windows.isEmpty()) throw new IllegalArgumentException("No panelist availability has been configured for this round.");
        int duration = round.getDurationMin();
        List<Long> assigned = new ArrayList<>();
        List<UnscheduledApplicant> unscheduled = new ArrayList<>();
        Set<String> localReservations = new HashSet<>();
        for (PlacementApplication app : candidates) {
            boolean booked = false;
            for (PanelAvailability window : windows) {
                LocalDate earliestDate = window.getAvailableFrom().toLocalDate().isAfter(request.startDate())
                        ? window.getAvailableFrom().toLocalDate() : request.startDate();
                LocalDateTime earliestAllowed = LocalDateTime.of(earliestDate, allowedStart);
                LocalDateTime cursor = window.getAvailableFrom().isAfter(earliestAllowed)
                        ? window.getAvailableFrom() : earliestAllowed;
                LocalDateTime windowEnd = window.getAvailableTo();
                while (!cursor.plusMinutes(duration).isAfter(windowEnd)) {
                    LocalDateTime slotEnd = cursor.plusMinutes(duration);
                    boolean inDateRange = !cursor.toLocalDate().isBefore(request.startDate()) && !cursor.toLocalDate().isAfter(request.endDate());
                    boolean inTimeRange = !cursor.toLocalTime().isBefore(allowedStart) && !slotEnd.toLocalTime().isAfter(allowedEnd);
                    String reservationKey = window.getPanelist().getId() + "|" + cursor + "|" + slotEnd;
                    if (inDateRange && inTimeRange && !localReservations.contains(reservationKey)
                            && !slots.hasPanelistOverlap(window.getPanelist().getId(), cursor, slotEnd, null, SlotStatus.CANCELLED)
                            && !slots.hasStudentOverlap(app.getStudent().getId(), cursor, slotEnd, null, SlotStatus.CANCELLED)
                            && noLocalStudentConflict(localReservations, app.getStudent().getId(), cursor, slotEnd)) {
                        InterviewSlot slot = new InterviewSlot(); slot.setApplication(app); slot.setRound(round);
                        slot.setPanelist(window.getPanelist()); slot.setStartAt(cursor); slot.setEndAt(slotEnd);
                        slot.setRoom(request.room() == null || request.room().isBlank() ? "TBD" : request.room());
                        InterviewSlot saved = slots.saveAndFlush(slot);
                        assigned.add(app.getId()); localReservations.add(reservationKey);
                        localReservations.add("STUDENT:" + app.getStudent().getId() + "|" + cursor + "|" + slotEnd);
                        events.studentEvent("SLOT_ASSIGNED", app.getStudent().getId(), saved.getId(),
                                "An interview slot has been assigned.", Map.of("driveId", round.getDrive().getId(), "roundId", roundId, "startAt", cursor.toString()));
                        booked = true; break;
                    }
                    cursor = cursor.plusMinutes(duration);
                }
                if (booked) break;
            }
            if (!booked) unscheduled.add(new UnscheduledApplicant(app.getId(), app.getStudent().getFullName(),
                    "No available panelist slot without a student or panelist conflict."));
        }
        audit.record(actor, "INTERVIEWS_AUTO_SCHEDULED", "ROUND", roundId,
                "Scheduled " + assigned.size() + " of " + candidates.size() + " shortlisted applicants.");
        events.driveEvent("SCHEDULE_UPDATED", round.getDrive().getId(), "Interview schedule updated.",
                Map.of("roundId", roundId, "scheduled", assigned.size(), "unscheduled", unscheduled.size()));
        return new ScheduleResult(assigned.size(), assigned, unscheduled);
    }

    @Transactional(readOnly = true)
    public List<SlotView> listSlots(Long roundId, Long studentId) {
        return slots.search(roundId, studentId).stream().map(views::slot).toList();
    }

    @Transactional
    public SlotView reschedule(Long slotId, RescheduleSlotRequest request, Long actorId) {
        UserAccount actor = users.requireType(actorId, UserType.RECRUITER);
        InterviewSlot slot = slots.findById(slotId).orElseThrow(() -> new ResourceNotFoundException("Interview slot not found."));
        if (!request.startAt().isBefore(request.endAt())) throw new IllegalArgumentException("Interview end must be after start.");
        UserAccount panelist = request.panelistId() == null ? slot.getPanelist() : users.user(request.panelistId());
        if (panelist.getUserType() == UserType.STUDENT) throw new IllegalArgumentException("Panelist must be a recruiter or officer.");
        boolean withinAvailability = availabilities.findByRoundIdAndPanelistIdOrderByAvailableFrom(slot.getRound().getId(), panelist.getId()).stream()
                .anyMatch(window -> !request.startAt().isBefore(window.getAvailableFrom())
                        && !request.endAt().isAfter(window.getAvailableTo()));
        if (!withinAvailability) throw new IllegalArgumentException("The selected panelist is not available for the full interview interval.");
        if (slots.hasPanelistOverlap(panelist.getId(), request.startAt(), request.endAt(), slotId, SlotStatus.CANCELLED)
                || slots.hasStudentOverlap(slot.getApplication().getStudent().getId(), request.startAt(), request.endAt(), slotId, SlotStatus.CANCELLED)) {
            throw new IllegalArgumentException("This change conflicts with another interview for the student or panelist.");
        }
        slot.setPanelist(panelist); slot.setStartAt(request.startAt()); slot.setEndAt(request.endAt());
        if (request.room() != null) slot.setRoom(request.room());
        InterviewSlot saved = slots.save(slot);
        audit.record(actor, "INTERVIEW_RESCHEDULED", "INTERVIEW_SLOT", slotId,
                "Rescheduled to " + request.startAt() + " with " + panelist.getFullName());
        events.studentEvent("SLOT_ASSIGNED", slot.getApplication().getStudent().getId(), slotId,
                "Your interview has been rescheduled.", Map.of("startAt", request.startAt().toString()));
        return views.slot(saved);
    }

    @Transactional
    public SlotView feedback(Long slotId, FeedbackRequest request, Long actorId) {
        UserAccount actor = users.requireType(actorId, UserType.RECRUITER);
        InterviewSlot slot = slots.findById(slotId).orElseThrow(() -> new ResourceNotFoundException("Interview slot not found."));
        if (request.score().compareTo(java.math.BigDecimal.ZERO) < 0 || request.score().compareTo(new java.math.BigDecimal("10")) > 0)
            throw new IllegalArgumentException("Interview score must be between 0 and 10.");
        slot.setScore(request.score()); slot.setFeedback(request.feedback()); slot.setStatus(SlotStatus.COMPLETED);
        audit.record(actor, "INTERVIEW_FEEDBACK_RECORDED", "INTERVIEW_SLOT", slotId, "Panel feedback recorded.");
        return views.slot(slots.save(slot));
    }

    private boolean noLocalStudentConflict(Set<String> reservations, Long studentId, LocalDateTime start, LocalDateTime end) {
        String prefix = "STUDENT:" + studentId + "|";
        for (String value : reservations) {
            if (!value.startsWith(prefix)) continue;
            String[] parts = value.substring(prefix.length()).split("\\|", 2);
            LocalDateTime otherStart = LocalDateTime.parse(parts[0]);
            LocalDateTime otherEnd = LocalDateTime.parse(parts[1]);
            if (start.isBefore(otherEnd) && otherStart.isBefore(end)) return false;
        }
        return true;
    }
    private DriveRound findRound(Long id) { return rounds.findById(id).orElseThrow(() -> new ResourceNotFoundException("Round not found: " + id)); }
    private AvailabilityView toAvailabilityView(PanelAvailability a) {
        return new AvailabilityView(a.getId(), a.getPanelist().getId(), a.getPanelist().getFullName(), a.getAvailableFrom(), a.getAvailableTo());
    }
}
