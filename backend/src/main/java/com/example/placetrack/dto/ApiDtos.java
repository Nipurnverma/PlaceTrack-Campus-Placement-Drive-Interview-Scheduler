package com.example.placetrack.dto;

import com.example.placetrack.model.enums.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ApiDtos {
    private ApiDtos() {}

    public record UserView(Long id, String fullName, String email, UserType userType, String companyName) {}
    public record CompanyView(Long id, String name, String sector, CompanyCategory category, String website, String description) {}
    public record CompanyRequest(@NotBlank String name, String sector, CompanyCategory category, String website, String description) {}

    public record StudentProfileView(Long userId, String fullName, String email, String rollNo, String branch,
                                     Double cgpa, Integer graduationYear, Integer activeBacklogs, Set<String> skills,
                                     PlacedStatus placedStatus, BigDecimal highestPackage) {}
    public record StudentProfileRequest(@NotBlank String rollNo, @NotBlank String branch,
                                        @NotNull @DecimalMin("0.0") @DecimalMax("10.0") Double cgpa,
                                        @NotNull @Min(2020) @Max(2100) Integer graduationYear,
                                        @NotNull @Min(0) Integer activeBacklogs, Set<String> skills) {}
    public record StudentImportResult(int imported, List<String> errors) {}

    public record RuleRequest(@NotBlank String field, @NotBlank String operator, @NotBlank String value,
                              boolean required) {}
    public record RoundRequest(@NotNull @Min(1) Integer roundNo, @NotBlank String name,
                               @NotBlank String type, @NotNull @Min(5) @Max(480) Integer durationMin) {}
    public record DriveRequest(@NotNull Long companyId, @NotBlank String title,
                               @NotNull @DecimalMin("0.1") BigDecimal packageLpa, @NotBlank String location,
                               @NotNull LocalDate deadline, @NotEmpty List<RoundRequest> rounds,
                               @NotEmpty List<RuleRequest> rules) {}
    public record RoundView(Long id, Integer roundNo, String name, RoundType type, Integer durationMin) {}
    public record RuleView(Long id, String field, String operator, String value, boolean required) {}
    public record DriveView(Long id, String title, CompanyView company, BigDecimal packageLpa, String location,
                            LocalDate deadline, DriveStatus status, Long createdById, String createdByName,
                            long applicantCount, List<RoundView> rounds, List<RuleView> rules,
                            Boolean eligible, List<String> eligibilityReasons) {}
    public record EligibilityCandidate(Long studentId, String fullName, String rollNo, String branch, Double cgpa,
                                       boolean eligible, boolean overridden, List<String> reasons) {}
    public record EligibilityResponse(Long driveId, long totalStudents, long eligibleCount,
                                      List<EligibilityCandidate> candidates, Map<String, Long> exclusionReasons) {}
    public record OverrideRequest(@NotNull Long studentId, @NotBlank String note) {}
    public record ApproveRequest(boolean approved, String note) {}

    public record ApplyRequest(@NotNull Long driveId, @NotNull Long studentId) {}
    public record MoveApplicationRequest(@NotBlank String stage, Long roundId, String remarks, BigDecimal offeredPackage) {}
    public record ApplicationView(Long id, Long driveId, String driveTitle, String companyName, BigDecimal packageLpa,
                                  Long studentId, String studentName, String rollNo, String branch, Double cgpa,
                                  Long currentRoundId, String currentRoundName, Integer currentRoundNo,
                                  ApplicationStage stage, BigDecimal offeredPackage, LocalDateTime appliedAt,
                                  String remarks, BigDecimal latestScore, String draftDecision, BigDecimal draftOfferedPackage,
                                  Long draftRoundId, String draftRoundName, Integer draftRoundNo,
                                  LocalDateTime nextInterviewAt, String panelistName) {}
    public record PublishResultsRequest(@NotNull Long roundId) {}
    public record ScoreUploadResult(int processed, int accepted, int rejected, List<String> errors, BigDecimal cutoff) {}

    public record AvailabilityRequest(@NotNull Long panelistId, @NotNull LocalDateTime availableFrom,
                                      @NotNull LocalDateTime availableTo) {}
    public record AvailabilityView(Long id, Long panelistId, String panelistName,
                                   LocalDateTime availableFrom, LocalDateTime availableTo) {}
    public record ScheduleRequest(@NotNull LocalDate startDate, @NotNull LocalDate endDate,
                                  @NotNull String startTime, @NotNull String endTime, String room) {}
    public record ScheduleResult(int scheduled, List<Long> scheduledApplicationIds,
                                 List<UnscheduledApplicant> unscheduled) {}
    public record UnscheduledApplicant(Long applicationId, String studentName, String reason) {}
    public record RescheduleSlotRequest(@NotNull LocalDateTime startAt, @NotNull LocalDateTime endAt,
                                        Long panelistId, String room) {}
    public record FeedbackRequest(@NotNull BigDecimal score, String feedback) {}
    public record SlotView(Long id, Long applicationId, Long driveId, String driveTitle, Long roundId,
                           String roundName, Long studentId, String studentName, Long panelistId,
                           String panelistName, LocalDateTime startAt, LocalDateTime endAt,
                           SlotStatus status, String room, BigDecimal score, String feedback) {}

    public record DashboardView(long eligibleDrives, long applied, long interviews, long offers,
                                StudentProfileView profile, SlotView nextInterview, List<ApplicationView> applications) {}
    public record BranchStat(String branch, long totalStudents, long placedStudents, double placementPercent) {}
    public record FunnelStat(String stage, long count) {}
    public record CompanyStat(String company, long selected, BigDecimal packageLpa) {}
    public record PackageBand(String band, long count) {}
    public record ReportSummary(long totalStudents, long placedStudents, double placementPercent,
                                BigDecimal highestPackage, BigDecimal averagePackage, BigDecimal medianPackage,
                                long companies, List<BranchStat> placementByBranch,
                                List<FunnelStat> driveFunnel, List<CompanyStat> companySelections,
                                List<PackageBand> packageDistribution) {}
    public record ApiError(LocalDateTime timestamp, int status, String error, String message,
                           String path, Map<String, String> fieldErrors, List<String> reasons) {}
    public record EventMessage(String event, Long entityId, Long studentId, String message, LocalDateTime at,
                               Map<String, Object> data) {}
}
