package com.example.placetrack.service;

import com.example.placetrack.dto.ApiDtos.*;
import com.example.placetrack.model.entity.*;
import com.example.placetrack.model.enums.*;
import com.example.placetrack.repository.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.io.ByteArrayOutputStream;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReportsService {
    private final StudentProfileRepository profiles;
    private final CompanyRepository companies;
    private final DriveRepository drives;
    private final PlacementApplicationRepository applications;
    public ReportsService(StudentProfileRepository profiles, CompanyRepository companies,
                          DriveRepository drives, PlacementApplicationRepository applications) {
        this.profiles = profiles; this.companies = companies; this.drives = drives; this.applications = applications;
    }

    @Transactional(readOnly = true)
    public ReportSummary summary(Long driveId) {
        List<StudentProfile> all = profiles.findAll();
        List<StudentProfile> placed = all.stream().filter(p -> p.getPlacedStatus() != PlacedStatus.UNPLACED).toList();
        List<BigDecimal> packages = placed.stream().map(StudentProfile::getHighestPackage).filter(Objects::nonNull)
                .filter(v -> v.compareTo(BigDecimal.ZERO) > 0).sorted().toList();
        BigDecimal highest = packages.stream().max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        BigDecimal average = packages.isEmpty() ? BigDecimal.ZERO : packages.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(packages.size()), 2, RoundingMode.HALF_UP);
        BigDecimal median = median(packages);
        double percent = all.isEmpty() ? 0 : round(placed.size() * 100.0 / all.size());
        Map<String, List<StudentProfile>> grouped = all.stream().collect(Collectors.groupingBy(StudentProfile::getBranch, TreeMap::new, Collectors.toList()));
        List<BranchStat> branchStats = grouped.entrySet().stream().map(e -> {
            long p = e.getValue().stream().filter(s -> s.getPlacedStatus() != PlacedStatus.UNPLACED).count();
            return new BranchStat(e.getKey(), e.getValue().size(), p, e.getValue().isEmpty() ? 0 : round(p * 100.0 / e.getValue().size()));
        }).toList();

        Map<String, List<PlacementApplication>> selectedByCompany = new LinkedHashMap<>();
        for (Drive drive : drives.findAll()) {
            for (PlacementApplication app : applications.findByDriveIdOrderByAppliedAtAsc(drive.getId())) {
                if (app.getStage() == ApplicationStage.SELECTED || app.getStage() == ApplicationStage.OFFER_ACCEPTED) {
                    selectedByCompany.computeIfAbsent(drive.getCompany().getName(), k -> new ArrayList<>()).add(app);
                }
            }
        }
        List<CompanyStat> companyStats = selectedByCompany.entrySet().stream().map(e -> {
            BigDecimal avg = e.getValue().stream().map(a -> a.getOfferedPackage() == null ? a.getDrive().getPackageLpa() : a.getOfferedPackage())
                    .reduce(BigDecimal.ZERO, BigDecimal::add).divide(BigDecimal.valueOf(e.getValue().size()), 2, RoundingMode.HALF_UP);
            return new CompanyStat(e.getKey(), e.getValue().size(), avg);
        }).sorted(Comparator.comparingLong(CompanyStat::selected).reversed()).toList();

        Drive funnelDrive = driveId == null ? drives.findAll().stream().findFirst().orElse(null) : drives.findById(driveId).orElse(null);
        List<FunnelStat> funnel = new ArrayList<>();
        if (funnelDrive != null) {
            for (ApplicationStage stage : List.of(ApplicationStage.APPLIED, ApplicationStage.SHORTLISTED,
                    ApplicationStage.IN_ROUND, ApplicationStage.SELECTED, ApplicationStage.REJECTED)) {
                funnel.add(new FunnelStat(stage.name(), applications.countByDriveIdAndStage(funnelDrive.getId(), stage)));
            }
        }
        Map<String, Long> bandCounts = new LinkedHashMap<>();
        bandCounts.put("Below 4 LPA", 0L); bandCounts.put("4–6 LPA", 0L);
        bandCounts.put("6–10 LPA", 0L); bandCounts.put("10+ LPA", 0L);
        for (BigDecimal pkg : packages) {
            if (pkg.compareTo(new BigDecimal("4")) < 0) bandCounts.compute("Below 4 LPA", (k, v) -> v + 1);
            else if (pkg.compareTo(new BigDecimal("6")) < 0) bandCounts.compute("4–6 LPA", (k, v) -> v + 1);
            else if (pkg.compareTo(new BigDecimal("10")) < 0) bandCounts.compute("6–10 LPA", (k, v) -> v + 1);
            else bandCounts.compute("10+ LPA", (k, v) -> v + 1);
        }
        List<PackageBand> packageDistribution = bandCounts.entrySet().stream().map(e -> new PackageBand(e.getKey(), e.getValue())).toList();
        return new ReportSummary(all.size(), placed.size(), percent, highest, average, median,
                companies.count(), branchStats, funnel, companyStats, packageDistribution);
    }

    @Transactional(readOnly = true)
    public byte[] export(String format) {
        ReportSummary s = summary(null);
        if ("csv".equalsIgnoreCase(format)) return csv(s);
        if (!"xlsx".equalsIgnoreCase(format) && !"excel".equalsIgnoreCase(format)) throw new IllegalArgumentException("Format must be csv or xlsx.");
        return excel(s);
    }

    private byte[] csv(ReportSummary s) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream();
             OutputStreamWriter writer = new OutputStreamWriter(out, StandardCharsets.UTF_8);
             CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT)) {
            printer.printRecord("Metric", "Value");
            printer.printRecord("Total students", s.totalStudents()); printer.printRecord("Placed students", s.placedStudents());
            printer.printRecord("Placement percentage", s.placementPercent()); printer.printRecord("Highest package (LPA)", s.highestPackage());
            printer.printRecord("Average package (LPA)", s.averagePackage()); printer.printRecord("Median package (LPA)", s.medianPackage());
            printer.printRecord(); printer.printRecord("Branch", "Total", "Placed", "Placement %");
            for (BranchStat b : s.placementByBranch()) printer.printRecord(b.branch(), b.totalStudents(), b.placedStudents(), b.placementPercent());
            printer.printRecord(); printer.printRecord("Company", "Selections", "Average package (LPA)");
            for (CompanyStat c : s.companySelections()) printer.printRecord(c.company(), c.selected(), c.packageLpa());
            printer.printRecord(); printer.printRecord("Drive funnel stage", "Applicants");
            for (FunnelStat f : s.driveFunnel()) printer.printRecord(f.stage(), f.count());
            printer.printRecord(); printer.printRecord("Package band", "Students");
            for (PackageBand b : s.packageDistribution()) printer.printRecord(b.band(), b.count());
            printer.flush(); return out.toByteArray();
        } catch (Exception ex) { throw new IllegalStateException("Could not export CSV.", ex); }
    }

    private byte[] excel(ReportSummary s) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet summary = workbook.createSheet("Summary");
            String[][] metrics = {{"Metric", "Value"}, {"Total students", String.valueOf(s.totalStudents())},
                    {"Placed students", String.valueOf(s.placedStudents())}, {"Placement percentage", String.valueOf(s.placementPercent())},
                    {"Highest package (LPA)", s.highestPackage().toPlainString()}, {"Average package (LPA)", s.averagePackage().toPlainString()},
                    {"Median package (LPA)", s.medianPackage().toPlainString()}, {"Companies", String.valueOf(s.companies())}};
            for (int i = 0; i < metrics.length; i++) { Row row = summary.createRow(i); for (int j = 0; j < 2; j++) row.createCell(j).setCellValue(metrics[i][j]); }
            Sheet branch = workbook.createSheet("Placement by Branch");
            String[] bh = {"Branch", "Total Students", "Placed Students", "Placement %"};
            Row br = branch.createRow(0); for (int i = 0; i < bh.length; i++) br.createCell(i).setCellValue(bh[i]);
            int rowNo = 1; for (BranchStat b : s.placementByBranch()) { Row r = branch.createRow(rowNo++); r.createCell(0).setCellValue(b.branch()); r.createCell(1).setCellValue(b.totalStudents()); r.createCell(2).setCellValue(b.placedStudents()); r.createCell(3).setCellValue(b.placementPercent()); }
            Sheet company = workbook.createSheet("Company Selections");
            Row ch = company.createRow(0); ch.createCell(0).setCellValue("Company"); ch.createCell(1).setCellValue("Selections"); ch.createCell(2).setCellValue("Average Package LPA");
            rowNo = 1; for (CompanyStat c : s.companySelections()) { Row r = company.createRow(rowNo++); r.createCell(0).setCellValue(c.company()); r.createCell(1).setCellValue(c.selected()); r.createCell(2).setCellValue(c.packageLpa().doubleValue()); }
            Sheet funnel = workbook.createSheet("Drive Funnel");
            Row fh = funnel.createRow(0); fh.createCell(0).setCellValue("Stage"); fh.createCell(1).setCellValue("Applicants");
            rowNo = 1; for (FunnelStat f : s.driveFunnel()) { Row r = funnel.createRow(rowNo++); r.createCell(0).setCellValue(f.stage()); r.createCell(1).setCellValue(f.count()); }
            Sheet packageSplit = workbook.createSheet("Package Distribution");
            Row ph = packageSplit.createRow(0); ph.createCell(0).setCellValue("Package Band"); ph.createCell(1).setCellValue("Students");
            rowNo = 1; for (PackageBand b : s.packageDistribution()) { Row r = packageSplit.createRow(rowNo++); r.createCell(0).setCellValue(b.band()); r.createCell(1).setCellValue(b.count()); }
            for (Sheet sheet : List.of(summary, branch, company, funnel, packageSplit)) for (int i = 0; i < 5; i++) sheet.autoSizeColumn(i);
            workbook.write(out); return out.toByteArray();
        } catch (Exception ex) { throw new IllegalStateException("Could not export Excel.", ex); }
    }
    private BigDecimal median(List<BigDecimal> values) {
        if (values.isEmpty()) return BigDecimal.ZERO;
        int n = values.size(); return n % 2 == 1 ? values.get(n / 2) : values.get(n / 2 - 1).add(values.get(n / 2)).divide(new BigDecimal("2"), 2, RoundingMode.HALF_UP);
    }
    private double round(double v) { return Math.round(v * 100.0) / 100.0; }
}
