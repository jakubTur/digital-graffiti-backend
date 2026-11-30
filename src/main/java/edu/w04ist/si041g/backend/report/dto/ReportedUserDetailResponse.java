package edu.w04ist.si041g.backend.report.dto;

import java.time.Instant;
import java.util.List;

public record ReportedUserDetailResponse(
        UserProfile user,
        List<ReportEntry> reports,
        List<ReportedPost> posts
) {
    public record UserProfile(
            Long id,
            String nickname,
            String email,
            String bio,
            Instant createdAt,
            boolean active,
            boolean verified,
            String profileImageUrl
    ) {}

    public record ReportEntry(
            String reason,
            Instant reportDate,
            String reporterNickname
    ) {}

    public record ReportedPost(
            Long id,
            Instant postedAt,
            String backgroundImageUrl,
            boolean active,
            boolean containsReportedUserDrawing,
            List<DrawingLayer> drawings
    ) {}

    public record DrawingLayer(
            Long id,
            Long originId,
            Long userId,
            String imageUrl,
            Instant createdAt
    ) {}
}