package com.foodbridge.report;

import java.time.Instant;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.common.api.ApiException;
import com.foodbridge.report.dto.ImpactReportDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ImpactReportController {
    private final ImpactReportService reportService;

    @GetMapping("/impact")
    public ResponseEntity<ImpactReportDto> impact(
        @AuthenticationPrincipal AuthenticatedUser user,
        @RequestParam(required = false) Instant from,
        @RequestParam(required = false) Instant to,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) Long orgId) {
        return ResponseEntity.ok(reportService.buildReport(user, from, to, category, orgId));
    }

    @GetMapping("/impact/export")
    public ResponseEntity<byte[]> export(
        @AuthenticationPrincipal AuthenticatedUser user,
        @RequestParam(defaultValue = "csv") String format,
        @RequestParam(required = false) Instant from,
        @RequestParam(required = false) Instant to,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) Long orgId) {
        if (!"csv".equalsIgnoreCase(format)) {
            throw ApiException.badRequest("UNSUPPORTED_EXPORT_FORMAT",
                "Only CSV export is supported on this endpoint (use browser print for PDF)");
        }
        byte[] csv = reportService.exportCsv(user, from, to, category, orgId);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_TYPE, "text/csv; charset=utf-8")
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"foodbridge-impact-report.csv\"")
            .contentType(MediaType.parseMediaType("text/csv"))
            .body(csv);
    }
}
