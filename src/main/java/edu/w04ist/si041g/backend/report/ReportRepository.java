package edu.w04ist.si041g.backend.report;

import ch.qos.logback.core.joran.sanity.Pair;
import edu.w04ist.si041g.backend.report.dto.ReportedUserResponse;
import edu.w04ist.si041g.backend.user.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReportRepository extends JpaRepository<Report, Long> {
    @Query("""
    SELECT new edu.w04ist.si041g.backend.report.dto.ReportedUserResponse(
        r.reportedUser.id, r.reportedUser.nickname, COUNT(r)
    )
    FROM Report r
    GROUP BY r.reportedUser.id, r.reportedUser.nickname
    ORDER BY COUNT(r) DESC
""")
    List<ReportedUserResponse> findAllReportedUsers();
    @Modifying
    @Query("DELETE FROM Report r WHERE r.reportedUser.id = :userId")
    int deleteAllForReportedUser(@Param("userId") Long userId);
    List<Report> findAllByReportedUser_IdOrderByReportDateDesc(Long userId);
}
