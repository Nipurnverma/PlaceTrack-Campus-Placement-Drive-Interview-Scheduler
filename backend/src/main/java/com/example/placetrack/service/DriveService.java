package com.example.placetrack.service;

import com.example.placetrack.dto.ApiDtos.*;
import com.example.placetrack.exception.ResourceNotFoundException;
import com.example.placetrack.model.entity.*;
import com.example.placetrack.model.enums.*;
import com.example.placetrack.repository.*;
import com.example.placetrack.websocket.PlacementEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DriveService {
    private final DriveRepository drives;
    private final CompanyRepository companies;
    private final UserLookupService users;
    private final EligibilityService eligibility;
    private final EligibilityOverrideRepository overrides;
    private final StudentProfileRepository profiles;
    private final ViewMapper views;
    private final AuditService audit;
    private final PlacementEventPublisher events;
    private final OfferPolicyService offerPolicy;

    public DriveService(DriveRepository drives, CompanyRepository companies, UserLookupService users,
                        EligibilityService eligibility, EligibilityOverrideRepository overrides,
                        StudentProfileRepository profiles, ViewMapper views, AuditService audit,
                        PlacementEventPublisher events, OfferPolicyService offerPolicy) {
        this.drives = drives; this.companies = companies; this.users = users; this.eligibility = eligibility;
        this.overrides = overrides; this.profiles = profiles; this.views = views; this.audit = audit;
        this.events = events; this.offerPolicy = offerPolicy;
    }

    @Transactional
    public DriveView create(DriveRequest request, Long actorId) {
        UserAccount actor = users.requireType(actorId, UserType.RECRUITER);
        Company company = companies.findById(request.companyId())
                .orElseThrow(() -> new ResourceNotFoundException("Company not found: " + request.companyId()));
        Drive drive = new Drive();
        drive.setCompany(company); drive.setTitle(request.title().trim()); drive.setPackageLpa(request.packageLpa());
        drive.setLocation(request.location().trim()); drive.setDeadline(request.deadline());
        drive.setStatus(DriveStatus.DRAFT); drive.setCreatedBy(actor);
        Set<Integer> roundNos = new HashSet<>();
        for (RoundRequest rr : request.rounds()) {
            if (!roundNos.add(rr.roundNo())) throw new IllegalArgumentException("Round numbers must be unique.");
            DriveRound round = new DriveRound(); round.setDrive(drive); round.setRoundNo(rr.roundNo());
            round.setName(rr.name().trim()); round.setType(parseRoundType(rr.type())); round.setDurationMin(rr.durationMin());
            drive.getRounds().add(round);
        }
        drive.getRounds().sort(Comparator.comparing(DriveRound::getRoundNo));
        for (RuleRequest ruleRequest : request.rules()) {
            EligibilityRule rule = new EligibilityRule(); rule.setDrive(drive);
            rule.setField(ruleRequest.field().trim().toUpperCase());
            rule.setOperator(normalizeOperator(ruleRequest.operator()));
            rule.setValue(ruleRequest.value().trim()); rule.setRequired(ruleRequest.required());
            drive.getRules().add(rule);
        }
        eligibility.validateDriveRules(drive.getRules());
        Drive saved = drives.save(drive);
        audit.record(actor, "DRIVE_CREATED", "DRIVE", saved.getId(), "Created draft drive " + saved.getTitle());
        return views.drive(saved, null);
    }

    @Transactional(readOnly = true)
    public List<DriveView> list(DriveStatus status, Long eligibleFor) {
        return drives.findAll().stream().filter(d -> status == null || d.getStatus() == status)
                .sorted(Comparator.comparing(Drive::getDeadline)).map(d -> views.drive(d, eligibleFor)).toList();
    }

    @Transactional(readOnly = true)
    public DriveView get(Long id, Long studentId) {
        return views.drive(findDrive(id), studentId);
    }

    @Transactional
    public DriveView approve(Long id, ApproveRequest request, Long actorId) {
        UserAccount actor = users.requireType(actorId, UserType.OFFICER);
        Drive drive = findDrive(id);
        if (drive.getStatus() != DriveStatus.DRAFT) throw new IllegalArgumentException("Only draft drives can be approved or rejected.");
        drive.setStatus(request.approved() ? DriveStatus.APPROVED : DriveStatus.REJECTED);
        audit.record(actor, request.approved() ? "DRIVE_APPROVED" : "DRIVE_REJECTED", "DRIVE", id, request.note());
        events.driveEvent(request.approved() ? "DRIVE_APPROVED" : "DRIVE_CLOSED", id,
                request.approved() ? "A new placement drive is approved." : "A placement drive was rejected.",
                Map.of("status", drive.getStatus().name()));
        return views.drive(drive, null);
    }

    @Transactional(readOnly = true)
    public EligibilityResponse eligibility(Long id) {
        Drive drive = findDrive(id);
        EligibilityResponse raw = eligibility.preview(drive);
        List<EligibilityCandidate> adjusted = new ArrayList<>();
        long count = 0;
        for (EligibilityCandidate candidate : raw.candidates()) {
            boolean overridden = overrides.findByDriveIdAndStudentId(id, candidate.studentId()).isPresent();
            List<String> reasons = new ArrayList<>(candidate.reasons());
            if (overridden) reasons.clear();
            reasons.addAll(getOfferPolicyReasons(drive, candidate.studentId()));
            boolean eligibleNow = reasons.isEmpty();
            if (eligibleNow) count++;
            adjusted.add(new EligibilityCandidate(candidate.studentId(), candidate.fullName(), candidate.rollNo(),
                    candidate.branch(), candidate.cgpa(), eligibleNow, overridden, reasons));
        }
        return new EligibilityResponse(id, raw.totalStudents(), count, adjusted, raw.exclusionReasons());
    }

    @Transactional
    public void grantOverride(Long driveId, OverrideRequest request, Long actorId) {
        UserAccount actor = users.requireType(actorId, UserType.OFFICER);
        Drive drive = findDrive(driveId);
        UserAccount student = users.requireType(request.studentId(), UserType.STUDENT);
        EligibilityOverride override = overrides.findByDriveIdAndStudentId(driveId, request.studentId()).orElseGet(EligibilityOverride::new);
        override.setDrive(drive); override.setStudent(student); override.setCreatedBy(actor); override.setNote(request.note().trim());
        overrides.save(override);
        audit.record(actor, "ELIGIBILITY_OVERRIDE", "DRIVE", driveId, "Student " + student.getId() + ": " + request.note());
        events.studentEvent("ELIGIBILITY_OVERRIDE", student.getId(), driveId, "Your eligibility has been manually overridden.", Map.of("driveId", driveId));
    }

    @Transactional(readOnly = true)
    public EligibilityResponse preview(DriveRequest request) {
        Drive drive = new Drive();
        Company company = companies.findById(request.companyId()).orElseThrow(() -> new ResourceNotFoundException("Company not found."));
        drive.setCompany(company); drive.setTitle(request.title());
        List<EligibilityRule> rules = request.rules().stream().map(r -> {
            EligibilityRule e = new EligibilityRule(); e.setDrive(drive); e.setField(r.field().trim().toUpperCase());
            e.setOperator(normalizeOperator(r.operator())); e.setValue(r.value().trim()); e.setRequired(r.required()); return e;
        }).toList();
        eligibility.validateDriveRules(rules); drive.setRules(new ArrayList<>(rules));
        EligibilityResponse base = eligibility.preview(drive);
        List<EligibilityCandidate> result = new ArrayList<>(); long eligibleCount = 0;
        for (EligibilityCandidate c : base.candidates()) {
            List<String> reasons = new ArrayList<>(c.reasons());
            StudentProfile profile = profiles.findById(c.studentId()).orElse(null);
            if (profile != null) reasons.addAll(offerPolicy.failures(profile, drive));
            boolean ok = reasons.isEmpty(); if (ok) eligibleCount++;
            result.add(new EligibilityCandidate(c.studentId(), c.fullName(), c.rollNo(), c.branch(), c.cgpa(), ok, false, reasons));
        }
        return new EligibilityResponse(null, base.totalStudents(), eligibleCount, result, base.exclusionReasons());
    }

    @Transactional(readOnly = true)
    public Drive findDrive(Long id) {
        return drives.findById(id).orElseThrow(() -> new ResourceNotFoundException("Drive not found: " + id));
    }

    private List<String> getOfferPolicyReasons(Drive drive, Long studentId) {
        StudentProfile profile = profiles.findById(studentId).orElse(null);
        return profile == null ? List.of() : offerPolicy.failures(profile, drive);
    }
    private RoundType parseRoundType(String type) {
        try { return RoundType.valueOf(type.trim().toUpperCase()); }
        catch (Exception ex) { throw new IllegalArgumentException("Invalid round type: " + type + ". Use APTITUDE, TECH, GD or HR."); }
    }
    private String normalizeOperator(String op) { return op.trim().toUpperCase(); }
}
