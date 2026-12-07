package com.example.placetrack.controller;

import com.example.placetrack.dto.ApiDtos.ReportSummary;
import com.example.placetrack.service.ReportsService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
    private final ReportsService reports;
    public ReportController(ReportsService reports) { this.reports = reports; }
    @GetMapping("/summary") public ReportSummary summary(@RequestParam(required = false) Long driveId) { return reports.summary(driveId); }
    @GetMapping("/export") public ResponseEntity<byte[]> export(@RequestParam(defaultValue = "csv") String format) {
        boolean xlsx = format.equalsIgnoreCase("xlsx") || format.equalsIgnoreCase("excel");
        byte[] data = reports.export(format);
        String name = xlsx ? "placetrack-report.xlsx" : "placetrack-report.csv";
        MediaType type = xlsx ? MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet") : MediaType.parseMediaType("text/csv; charset=utf-8");
        return ResponseEntity.ok().contentType(type).header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + name + "\"").body(data);
    }
}
