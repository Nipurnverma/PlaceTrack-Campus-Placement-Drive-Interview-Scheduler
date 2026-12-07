package com.example.placetrack.service;

import com.example.placetrack.dto.ApiDtos.*;
import com.example.placetrack.model.entity.*;
import com.example.placetrack.model.enums.SlotStatus;
import com.example.placetrack.repository.*;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class ViewMapper {
    private final PlacementApplicationRepository applications;
    private final StudentProfileRepository profiles;
    private final EligibilityOverrideRepository overrides;
    private final EligibilityService eligibility;
    private final OfferPolicyService offerPolicy;
    private final RoundResultRepository results;
    private final InterviewSlotRepository slots;
    public ViewMapper(PlacementApplicationRepository applications, StudentProfileRepository profiles,
                      EligibilityOverrideRepository overrides, EligibilityService eligibility,
                      OfferPolicyService offerPolicy, RoundResultRepository results, InterviewSlotRepository slots) {
        this.applications = applications; this.profiles = profiles; this.overrides = overrides;
        this.eligibility = eligibility; this.offerPolicy = offerPolicy; this.results = results; this.slots = slots;
    }
    public CompanyView company(Company c) {
        return new CompanyView(c.getId(), c.getName(), c.getSector(), c.getCategory(), c.getWebsite(), c.getDescription());
    }
    public DriveView drive(Drive d, Long studentId) {
        Boolean eligible = null;
        List<String> reasons = List.of();
        if (studentId != null) {
            StudentProfile profile = profiles.findById(studentId).orElse(null);
            if (profile != null) {
                reasons = eligibility.evaluate(profile, d.getRules());
                reasons = new java.util.ArrayList<>(reasons);
                reasons.addAll(offerPolicy.failures(profile, d));
                boolean overridden = overrides.findByDriveIdAndStudentId(d.getId(), studentId).isPresent();
                if (overridden) reasons.clear();
                eligible = reasons.isEmpty();
            } else {
                eligible = false; reasons = List.of("Complete your student profile to check eligibility.");
            }
        }
        return new DriveView(d.getId(), d.getTitle(), company(d.getCompany()), d.getPackageLpa(), d.getLocation(),
                d.getDeadline(), d.getStatus(), d.getCreatedBy().getId(), d.getCreatedBy().getFullName(),
                applications.countByDriveId(d.getId()),
                d.getRounds().stream().map(r -> new RoundView(r.getId(), r.getRoundNo(), r.getName(), r.getType(), r.getDurationMin())).toList(),
                d.getRules().stream().map(r -> new RuleView(r.getId(), r.getField(), r.getOperator(), r.getValue(), r.isRequired())).toList(),
                eligible, reasons);
    }
    public ApplicationView application(PlacementApplication a) { return application(a, false); }
    public ApplicationView application(PlacementApplication a, boolean includeDrafts) {
        StudentProfile p = profiles.findById(a.getStudent().getId()).orElse(null);
        List<RoundResult> rr = results.findPublishedForApplication(a.getId());
        List<RoundResult> drafts = includeDrafts ? results.findDraftForApplication(a.getId()) : List.of();
        java.math.BigDecimal latestScore = !drafts.isEmpty() && drafts.get(0).getScore() != null ? drafts.get(0).getScore() : (rr.isEmpty() ? null : rr.get(0).getScore());
        String draftDecision = drafts.isEmpty() ? null : drafts.get(0).getDecision();
        java.math.BigDecimal draftPackage = drafts.isEmpty() ? null : drafts.get(0).getOfferedPackage();
        List<InterviewSlot> activeSlots = slots.findForApplication(a.getId(), SlotStatus.SCHEDULED);
        InterviewSlot next = activeSlots.isEmpty() ? null : activeSlots.get(0);
        return new ApplicationView(a.getId(), a.getDrive().getId(), a.getDrive().getTitle(),
                a.getDrive().getCompany().getName(), a.getDrive().getPackageLpa(), a.getStudent().getId(),
                a.getStudent().getFullName(), p == null ? null : p.getRollNo(), p == null ? null : p.getBranch(),
                p == null ? null : p.getCgpa(), a.getCurrentRound() == null ? null : a.getCurrentRound().getId(),
                a.getCurrentRound() == null ? null : a.getCurrentRound().getName(),
                a.getCurrentRound() == null ? null : a.getCurrentRound().getRoundNo(), a.getStage(),
                a.getOfferedPackage(), a.getAppliedAt(), a.getRemarks(), latestScore, draftDecision, draftPackage,
                drafts.isEmpty() ? null : drafts.get(0).getRound().getId(),
                drafts.isEmpty() ? null : drafts.get(0).getRound().getName(),
                drafts.isEmpty() ? null : drafts.get(0).getRound().getRoundNo(),
                next == null ? null : next.getStartAt(), next == null ? null : next.getPanelist().getFullName());
    }
    public SlotView slot(InterviewSlot s) {
        return new SlotView(s.getId(), s.getApplication().getId(), s.getApplication().getDrive().getId(),
                s.getApplication().getDrive().getTitle(), s.getRound().getId(), s.getRound().getName(),
                s.getApplication().getStudent().getId(), s.getApplication().getStudent().getFullName(),
                s.getPanelist().getId(), s.getPanelist().getFullName(), s.getStartAt(), s.getEndAt(),
                s.getStatus(), s.getRoom(), s.getScore(), s.getFeedback());
    }
    public StudentProfileView profile(StudentProfile p) {
        return new StudentProfileView(p.getUserId(), p.getUser().getFullName(), p.getUser().getEmail(), p.getRollNo(),
                p.getBranch(), p.getCgpa(), p.getGraduationYear(), p.getActiveBacklogs(), p.getSkills(),
                p.getPlacedStatus(), p.getHighestPackage());
    }
}
