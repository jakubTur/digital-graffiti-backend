package edu.w04ist.si041g.backend.report.dto;

public record ReportedUserResponse(
        Long reportedUserId,
        String nickname,
        Long reportCount
) {}