package edu.w04ist.si041g.backend.report;

import edu.w04ist.si041g.backend.report.dto.ReportedUserResponse;
import edu.w04ist.si041g.backend.user.User;
import edu.w04ist.si041g.backend.user.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReportService {
    private final ReportRepository reportRepository;
    private final UserRepository userRepository;

    ReportService(ReportRepository reportRepository, UserRepository userRepository) {
        this.reportRepository = reportRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Report createReport(Long user_id, String reported_Nickname, String reason) {
        Report report = new Report();
        User reportedUser = userRepository.findByNickname(reported_Nickname).orElseThrow(() -> new RuntimeException("Reported user not found"));
        User reporter = userRepository.findById(user_id).orElseThrow(() -> new RuntimeException("Reporter not found"));
        report.setReportedUser(reportedUser);
        report.setReporter(reporter);
        report.setReason(reason);
        report.setReportDate(java.time.Instant.now());
        return reportRepository.save(report);
    }

    public List<ReportedUserResponse> getReported() {
        return reportRepository.findAllReportedUsers();
    }
}
