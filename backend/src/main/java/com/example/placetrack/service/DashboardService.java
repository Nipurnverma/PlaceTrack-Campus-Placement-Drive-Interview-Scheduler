package com.example.placetrack.service;

import com.example.placetrack.dto.ApiDtos.*;
import com.example.placetrack.model.entity.*;
import com.example.placetrack.model.enums.*;
import com.example.placetrack.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class DashboardService {
    private final UserLookupService users;
    private final DriveService drives;
    private final PlacementApplicationRepository applications;
    private final InterviewSlotRepository slots;
    private final ViewMapper views;
    private final DriveRepository driveRepository;
    public DashboardService(UserLookupService users, DriveService drives, PlacementApplicationRepository applications,
                            InterviewSlotRepository slots, ViewMapper views, DriveRepository driveRepository) {
        this.users = users; this.drives = drives; this.applications = applications; this.slots = slots;
        this.views = views; this.driveRepository = driveRepository;
    }
    @Transactional(readOnly = true)
    public DashboardView studentDashboard(Long studentId) {
        StudentProfile profile = users.profile(studentId);
        List<DriveView> eligibleDrives = drives.list(null, studentId).stream()
                .filter(d -> (d.status() == DriveStatus.APPROVED || d.status() == DriveStatus.ONGOING) && Boolean.TRUE.equals(d.eligible()))
                .toList();
        List<PlacementApplication> raw = applications.findByStudentIdOrderByAppliedAtDesc(studentId);
        List<ApplicationView> appViews = raw.stream().map(views::application).toList();
        List<InterviewSlot> studentSlots = slots.search(null, studentId).stream()
                .filter(s -> s.getStatus() == SlotStatus.SCHEDULED)
                .filter(s -> !s.getStartAt().isBefore(java.time.LocalDateTime.now())).toList();
        SlotView next = studentSlots.isEmpty() ? null : views.slot(studentSlots.get(0));
        long offers = raw.stream().filter(a -> a.getStage() == ApplicationStage.SELECTED || a.getStage() == ApplicationStage.OFFER_ACCEPTED).count();
        return new DashboardView(eligibleDrives.size(), raw.size(), studentSlots.size(), offers,
                views.profile(profile), next, appViews);
    }
}
