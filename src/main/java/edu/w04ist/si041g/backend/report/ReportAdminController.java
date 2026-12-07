package edu.w04ist.si041g.backend.report;

import edu.w04ist.si041g.backend.report.dto.ReportedUserDetailResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/reports")
public class ReportAdminController {
    private final ReportService reportService;

    public ReportAdminController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/{userId}")
    public ReportedUserDetailResponse getReportDetails(@PathVariable Long userId) {
        return reportService.getReportedUserDetails(userId);
    }
    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> deleteReports(@PathVariable Long userId) {
        reportService.deleteReportsForUser(userId);
        return ResponseEntity.noContent().build();
    }
}