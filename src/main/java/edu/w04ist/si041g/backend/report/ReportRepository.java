package edu.w04ist.si041g.backend.report;

import ch.qos.logback.core.joran.sanity.Pair;
import edu.w04ist.si041g.backend.report.dto.ReportedUserResponse;
import edu.w04ist.si041g.backend.user.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ReportRepository extends JpaRepository<Report, Long> {
    @Query("""
        SELECT new edu.w04ist.si041g.backend.report.dto.ReportedUserResponse(r.reportedUser.id, COUNT(r))
        FROM Report r
        GROUP BY r.reportedUser
        ORDER BY COUNT(r) DESC
    """)
    List<ReportedUserResponse> findAllReportedUsers();
}
