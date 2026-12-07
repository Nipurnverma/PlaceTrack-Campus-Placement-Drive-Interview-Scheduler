package com.example.placetrack.service;

import com.example.placetrack.dto.ApiDtos.*;
import com.example.placetrack.exception.NotEligibleException;
import com.example.placetrack.exception.ResourceNotFoundException;
import com.example.placetrack.model.entity.*;
import com.example.placetrack.model.enums.*;
import com.example.placetrack.repository.*;
import com.example.placetrack.websocket.PlacementEventPublisher;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.InputStreamReader;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

@Service
public class ApplicationService {
    private final PlacementApplicationRepository applications;
    private final DriveService drives;
    private final UserLookupService users;
    private final EligibilityService eligibility;
    private final OfferPolicyService offerPolicy;
    private final EligibilityOverrideRepository overrides;
    private final StudentProfileRepository profiles;
    private final DriveRoundRepository rounds;
    private final RoundResultRepository results;
    private final UserAccountRepository userRepository;
    private final InterviewSlotRepository slots;
    private final ViewMapper views;
    private final AuditService audit;
    private final PlacementEventPublisher events;
    private final ObjectMapper objectMapper;

    public ApplicationService(PlacementApplicationRepository applications, DriveService drives, UserLookupService users,
                              EligibilityService eligibility, OfferPolicyService offerPolicy,
                              EligibilityOverrideRepository overrides, StudentProfileRepository profiles,
                              DriveRoundRepository rounds, RoundResultRepository results,
                              UserAccountRepository userRepository, InterviewSlotRepository slots,
                              ViewMapper views, AuditService audit, PlacementEventPublisher events,
                              ObjectMapper objectMapper) {
        this.applications = applications; this.drives = drives; this.users = users; this.eligibility = eligibility;
        this.offerPolicy = offerPolicy; this.overrides = overrides; this.profiles = profiles; this.rounds = rounds;
        this.results = results; this.userRepository = userRepository; this.slots = slots; this.views = views;
        this.audit = audit; this.events = events; this.objectMapper = objectMapper;
    }

    @Transactional
    public ApplicationView apply(ApplyRequest request, Long actorId) {
        UserAccount studentUser = users.requireType(request.studentId(), UserType.STUDENT);
        if (actorId != null && !actorId.equals(studentUser.getId())) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN,
                    "The active user must match the student submitting the application.");
        }
        Drive drive = drives.findDrive(request.driveId());
        if (drive.getStatus() != DriveStatus.APPROVED && drive.getStatus() != DriveStatus.ONGOING) {
            throw new NotEligibleException("This drive is not accepting applications.", List.of("Drive status is " + drive.getStatus()));
        }
        if (drive.getDeadline().isBefore(LocalDate.now())) {
            throw new NotEligibleException("The application deadline has passed.", List.of("Deadline: " + drive.getDeadline()));
        }
        if (applications.existsByDriveIdAndStudentId(drive.getId(), studentUser.getId())) {
            throw new IllegalArgumentException("You have already applied to this drive.");
        }
        StudentProfile profile = users.profile(studentUser.getId());
        List<String> reasons = new ArrayList<>(eligibility.evaluate(profile, drive.getRules()));
        boolean overridden = overrides.findByDriveIdAndStudentId(drive.getId(), studentUser.getId()).isPresent();
        if (overridden) reasons.clear();
        reasons.addAll(offerPolicy.failures(profile, drive));
        if (!reasons.isEmpty()) throw new NotEligibleException("Not eligible for this drive", reasons);

        PlacementApplication application = new PlacementApplication();
        application.setDrive(drive); application.setStudent(studentUser); application.setStage(ApplicationStage.APPLIED);
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("eligibleAtApplication", true); snapshot.put("overridden", overridden);
        snapshot.put("cgpa", profile.getCgpa()); snapshot.put("branch", profile.getBranch());
        snapshot.put("activeBacklogs", profile.getActiveBacklogs()); snapshot.put("graduationYear", profile.getGraduationYear());
        snapshot.put("skills", profile.getSkills()); snapshot.put("evaluatedAt", java.time.LocalDateTime.now().toString());
        try { application.setEligibilitySnapshot(objectMapper.writeValueAsString(snapshot)); }
        catch (JsonProcessingException ex) { throw new IllegalStateException("Could not store eligibility snapshot", ex); }
        PlacementApplication saved = applications.save(application);
        audit.record(studentUser, "APPLICATION_CREATED", "APPLICATION", saved.getId(), "Applied to " + drive.getTitle());
        events.driveEvent("APPLICANT_COUNT", drive.getId(), "A student applied to the drive.",
                Map.of("applicantCount", applications.countByDriveId(drive.getId())));
        events.studentEvent("APPLICATION_CREATED", studentUser.getId(), saved.getId(), "Your application was submitted.", Map.of("driveId", drive.getId()));
        return views.application(saved);
    }

    @Transactional(readOnly = true)
    public List<ApplicationView> list(Long driveId, Long studentId, Long actorId) {
        UserAccount actor = actorId == null ? null : users.user(actorId);
        if (actor != null && actor.getUserType() == UserType.STUDENT) {
            if (studentId != null && !actor.getId().equals(studentId)) throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN, "Students can only view their own applications.");
            studentId = actor.getId();
            List<PlacementApplication> records = applications.findByStudentIdOrderByAppliedAtDesc(studentId);
            return records.stream().map(a -> views.application(a, false)).toList();
        }
        if (studentId != null) {
            List<PlacementApplication> records = applications.findByStudentIdOrderByAppliedAtDesc(studentId);
            boolean includeDrafts = actor != null && actor.getUserType() != UserType.STUDENT;
            return records.stream().map(a -> views.application(a, includeDrafts)).toList();
        }
        if (driveId != null) {
            List<PlacementApplication> records = applications.findByDriveIdOrderByAppliedAtAsc(driveId);
            boolean includeDrafts = actor != null && actor.getUserType() != UserType.STUDENT;
            return records.stream().map(a -> views.application(a, includeDrafts)).toList();
        }
        throw new IllegalArgumentException("Provide driveId or studentId to filter applications.");
    }

    @Transactional
    public ApplicationView move(Long applicationId, MoveApplicationRequest request, Long actorId) {
        UserAccount actor = users.requireType(actorId, UserType.RECRUITER);
        PlacementApplication app = applications.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found: " + applicationId));
        ApplicationStage target;
        try { target = ApplicationStage.valueOf(request.stage().trim().toUpperCase()); }
        catch (Exception ex) { throw new IllegalArgumentException("Invalid application stage: " + request.stage()); }
        if (target == ApplicationStage.WITHDRAWN || target == ApplicationStage.OFFER_ACCEPTED) {
            throw new IllegalArgumentException("Use the dedicated student withdrawal flow or offer acceptance action.");
        }
        int currentRank = rank(app.getStage()); int targetRank = rank(target);
        List<DriveRound> driveRounds = rounds.findByDriveIdOrderByRoundNo(app.getDrive().getId());
        DriveRound targetRound = null;
        if (request.roundId() != null) {
            targetRound = rounds.findById(request.roundId()).orElseThrow(() -> new ResourceNotFoundException("Round not found."));
            if (!targetRound.getDrive().getId().equals(app.getDrive().getId())) throw new IllegalArgumentException("Round does not belong to this drive.");
        } else if (app.getCurrentRound() != null) {
            targetRound = app.getCurrentRound();
        } else if (!driveRounds.isEmpty()) {
            targetRound = driveRounds.get(0);
        }
        if (target == ApplicationStage.IN_ROUND && request.roundId() == null)
            throw new IllegalArgumentException("Select the round for an IN_ROUND application.");
        boolean movingBackwards = targetRank < currentRank
                || (app.getCurrentRound() != null && targetRound != null
                    && targetRound.getRoundNo() < app.getCurrentRound().getRoundNo());
        if (movingBackwards && (request.remarks() == null || request.remarks().isBlank()))
            throw new IllegalArgumentException("Moving an applicant backwards requires a note.");
        if (targetRound == null) throw new IllegalArgumentException("This drive has no configured rounds.");
        if (target == ApplicationStage.SELECTED && (request.offeredPackage() == null || request.offeredPackage().compareTo(BigDecimal.ZERO) <= 0))
            throw new IllegalArgumentException("Enter the offered package in LPA before selecting the student.");

        // Pipeline outcomes are recorded as drafts. The student's application stage and placed status
        // are changed only by the explicit Publish Results action.
        RoundResult draft = results.findByApplicationIdAndRoundId(app.getId(), targetRound.getId()).orElseGet(RoundResult::new);
        draft.setApplication(app); draft.setRound(targetRound); draft.setDecision(target.name());
        draft.setOfferedPackage(target == ApplicationStage.SELECTED ? request.offeredPackage() : null);
        draft.setRemarks(request.remarks()); draft.setPublished(false);
        results.save(draft);
        audit.record(actor, "PIPELINE_DECISION_DRAFTED", "APPLICATION", app.getId(),
                "Draft decision " + target + " for round " + targetRound.getName()
                        + (request.remarks() == null ? "" : ": " + request.remarks()));
        return views.application(app, true);
    }

    @Transactional
    public ApplicationView withdraw(Long applicationId, Long actorId) {
        UserAccount student = users.requireType(actorId, UserType.STUDENT);
        PlacementApplication app = applications.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found: " + applicationId));
        if (!app.getStudent().getId().equals(student.getId())) throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.FORBIDDEN, "You can only withdraw your own application.");
        boolean interviewStarted = !slots.findForApplication(app.getId(), SlotStatus.SCHEDULED).isEmpty();
        boolean scoresUploaded = results.existsByApplicationId(app.getId());
        if (interviewStarted || scoresUploaded || app.getStage() == ApplicationStage.SELECTED || app.getStage() == ApplicationStage.REJECTED) {
            throw new IllegalArgumentException("An application cannot be withdrawn after the first round has started.");
        }
        app.setStage(ApplicationStage.WITHDRAWN);
        audit.record(student, "APPLICATION_WITHDRAWN", "APPLICATION", app.getId(), "Student withdrew before first round.");
        events.driveEvent("APPLICANT_COUNT", app.getDrive().getId(), "An applicant withdrew.",
                Map.of("applicantCount", Math.max(0, applications.countByDriveId(app.getDrive().getId()) - 1)));
        return views.application(applications.save(app));
    }

    @Transactional
    public ScoreUploadResult uploadScores(Long driveId, Long roundId, BigDecimal cutoff, MultipartFile file, Long actorId) {
        UserAccount actor = users.requireType(actorId, UserType.RECRUITER);
        Drive drive = drives.findDrive(driveId);
        DriveRound round = rounds.findById(roundId).orElseThrow(() -> new ResourceNotFoundException("Round not found."));
        if (!round.getDrive().getId().equals(driveId)) throw new IllegalArgumentException("Round does not belong to this drive.");
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("Choose a CSV file to upload.");
        int processed = 0, accepted = 0, rejected = 0;
        List<String> errors = new ArrayList<>();
        try (Reader reader = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8);
             CSVParser parser = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).setIgnoreEmptyLines(true).build().parse(reader)) {
            Set<String> headers = parser.getHeaderMap().keySet().stream().map(h -> h.trim().toLowerCase()).collect(java.util.stream.Collectors.toSet());
            if (!headers.contains("email") && !headers.contains("rollno")) throw new IllegalArgumentException("CSV must include an email or rollNo column and a score column.");
            if (!headers.contains("score")) throw new IllegalArgumentException("CSV must include a score column.");
            for (CSVRecord record : parser) {
                processed++;
                try {
                    String scoreText = csvValue(record, "score").trim();
                    BigDecimal score = new BigDecimal(scoreText);
                    if (score.compareTo(BigDecimal.ZERO) < 0 || score.compareTo(new BigDecimal("100")) > 0)
                        throw new IllegalArgumentException("Score must be between 0 and 100.");
                    UserAccount studentUser = null;
                    if (headers.contains("email") && !csvValue(record, "email").isBlank()) {
                        studentUser = userRepository.findByEmailIgnoreCase(csvValue(record, "email").trim()).orElse(null);
                    }
                    if (studentUser == null && headers.contains("rollno") && !csvValue(record, "rollno").isBlank()) {
                        StudentProfile sp = profiles.findByRollNoIgnoreCase(csvValue(record, "rollno").trim()).orElse(null);
                        if (sp != null) studentUser = sp.getUser();
                    }
                    if (studentUser == null || studentUser.getUserType() != UserType.STUDENT)
                        throw new IllegalArgumentException("Student was not found. Use a valid email or rollNo.");
                    PlacementApplication app = applications.findByDriveIdAndStudentId(driveId, studentUser.getId())
                            .orElseThrow(() -> new IllegalArgumentException("This student has not applied to the selected drive."));
                    RoundResult result = results.findByApplicationIdAndRoundId(app.getId(), roundId).orElseGet(RoundResult::new);
                    result.setApplication(app); result.setRound(round); result.setScore(score);
                    boolean passed = score.compareTo(cutoff) >= 0;
                    result.setDecision(passed ? "SHORTLISTED" : "REJECTED"); result.setPublished(false);
                    results.save(result);
                    if (passed) accepted++; else rejected++;
                } catch (Exception rowEx) {
                    errors.add("Row " + (record.getRecordNumber() + 1) + ": " + rowEx.getMessage());
                }
            }
        } catch (IllegalArgumentException ex) { throw ex; }
        catch (Exception ex) { throw new IllegalArgumentException("Could not read CSV: " + ex.getMessage()); }
        audit.record(actor, "ROUND_SCORES_UPLOADED", "DRIVE", driveId,
                "Round " + round.getName() + ": " + processed + " rows, cutoff " + cutoff);
        return new ScoreUploadResult(processed, accepted, rejected, errors, cutoff);
    }

    @Transactional
    public Map<String, Object> publishResults(Long driveId, Long roundId, Long actorId) {
        UserAccount actor = users.requireType(actorId, UserType.RECRUITER);
        Drive drive = drives.findDrive(driveId);
        DriveRound round = rounds.findById(roundId).orElseThrow(() -> new ResourceNotFoundException("Round not found."));
        if (!round.getDrive().getId().equals(driveId)) throw new IllegalArgumentException("Round does not belong to this drive.");
        List<RoundResult> draftResults = results.findByRoundIdAndPublishedFalse(roundId);
        if (draftResults.isEmpty()) throw new IllegalArgumentException("There are no draft results to publish for this round.");
        List<DriveRound> driveRounds = rounds.findByDriveIdOrderByRoundNo(driveId);
        DriveRound nextRound = driveRounds.stream().filter(r -> r.getRoundNo() > round.getRoundNo())
                .min(Comparator.comparing(DriveRound::getRoundNo)).orElse(null);
        int shortlisted = 0, rejected = 0, selected = 0, advanced = 0;
        for (RoundResult result : draftResults) {
            PlacementApplication app = result.getApplication();
            String decision = result.getDecision() == null ? "" : result.getDecision().toUpperCase();
            if ("SHORTLISTED".equals(decision)) {
                shortlisted++;
                if (nextRound != null) { app.setCurrentRound(nextRound); app.setStage(ApplicationStage.IN_ROUND); advanced++; }
                else { app.setCurrentRound(round); app.setStage(ApplicationStage.SHORTLISTED); }
                events.studentEvent("SHORTLISTED", app.getStudent().getId(), app.getId(),
                        "You have been shortlisted for the next stage.", Map.of("driveId", driveId, "roundId", roundId));
            } else if ("IN_ROUND".equals(decision)) {
                app.setCurrentRound(round); app.setStage(ApplicationStage.IN_ROUND); advanced++;
                events.studentEvent("RESULT_PUBLISHED", app.getStudent().getId(), app.getId(),
                        "Your application has advanced to " + round.getName() + ".", Map.of("driveId", driveId, "roundId", roundId));
            } else if ("APPLIED".equals(decision)) {
                app.setCurrentRound(null); app.setStage(ApplicationStage.APPLIED);
                events.studentEvent("RESULT_PUBLISHED", app.getStudent().getId(), app.getId(),
                        "Your application pipeline status has been updated.", Map.of("driveId", driveId, "roundId", roundId));
            } else if ("REJECTED".equals(decision)) {
                rejected++; app.setCurrentRound(round); app.setStage(ApplicationStage.REJECTED);
                events.studentEvent("RESULT_PUBLISHED", app.getStudent().getId(), app.getId(),
                        "Your result for " + round.getName() + " has been published.", Map.of("driveId", driveId, "roundId", roundId, "result", "REJECTED"));
            } else if ("SELECTED".equals(decision)) {
                selected++; app.setCurrentRound(round); app.setStage(ApplicationStage.SELECTED);
                app.setOfferedPackage(result.getOfferedPackage());
                StudentProfile profile = users.profile(app.getStudent().getId());
                profile.setPlacedStatus(drive.getCompany().getCategory() == CompanyCategory.DREAM ? PlacedStatus.DREAM : PlacedStatus.PLACED);
                profile.setHighestPackage(result.getOfferedPackage()); profiles.save(profile);
                events.studentEvent("OFFER_RECEIVED", app.getStudent().getId(), app.getId(),
                        "Congratulations! You have received an offer from " + drive.getCompany().getName() + ".",
                        Map.of("driveId", driveId, "roundId", roundId, "packageLpa", result.getOfferedPackage()));
            } else {
                throw new IllegalArgumentException("Unsupported draft decision: " + decision);
            }
            if (result.getRemarks() != null && !result.getRemarks().isBlank()) app.setRemarks(result.getRemarks());
            result.setPublished(true); applications.save(app);
        }
        audit.record(actor, "ROUND_RESULTS_PUBLISHED", "DRIVE", driveId, "Published " + draftResults.size() + " results for " + round.getName());
        events.driveEvent("RESULT_PUBLISHED", driveId, "Round results have been published.",
                Map.of("roundId", roundId, "shortlisted", shortlisted, "rejected", rejected, "selected", selected));
        return Map.of("published", draftResults.size(), "shortlisted", shortlisted, "rejected", rejected,
                "selected", selected, "advanced", advanced);
    }

    private String csvValue(CSVRecord record, String column) {
        return record.toMap().entrySet().stream().filter(e -> e.getKey().trim().equalsIgnoreCase(column))
                .map(Map.Entry::getValue).findFirst().orElse("");
    }

    private int rank(ApplicationStage stage) {
        return switch (stage) {
            case APPLIED -> 0; case SHORTLISTED -> 1; case IN_ROUND -> 2; case SELECTED -> 3;
            case OFFER_ACCEPTED -> 4; case REJECTED, WITHDRAWN -> 5;
        };
    }
}
