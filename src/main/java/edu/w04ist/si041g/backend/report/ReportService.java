package edu.w04ist.si041g.backend.report;

import edu.w04ist.si041g.backend.drawing.DrawingRepository;
import edu.w04ist.si041g.backend.post.PostRepository;
import edu.w04ist.si041g.backend.report.dto.ReportedUserDetailResponse;
import edu.w04ist.si041g.backend.report.dto.ReportedUserResponse;
import edu.w04ist.si041g.backend.storage.SupabaseStorageService;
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
    private final PostRepository postRepository;
    private final DrawingRepository drawingRepository;
    private final SupabaseStorageService storage;

    public ReportService(
            ReportRepository reportRepository,
            UserRepository userRepository,
            PostRepository postRepository,
            DrawingRepository drawingRepository,
            SupabaseStorageService storage
    ) {
        this.reportRepository = reportRepository;
        this.userRepository = userRepository;
        this.postRepository = postRepository;
        this.drawingRepository = drawingRepository;
        this.storage = storage;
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

    @Transactional(readOnly = true)
    public ReportedUserDetailResponse getReportedUserDetails(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "User not found"));

        var profile = new ReportedUserDetailResponse.UserProfile(
                user.getId(),
                user.getNickname(),
                user.getEmail(),
                user.getBio(),
                user.getCreatedAt(),
                user.isActive(),
                user.isVerified(),
                user.getProfilePicturePath() == null
                        ? null
                        : storage.createSignedUrl(user.getProfilePicturePath())
        );

        var reports = reportRepository.findAllByReportedUser_IdOrderByReportDateDesc(userId)
                .stream()
                .map(report -> new ReportedUserDetailResponse.ReportEntry(
                        report.getReason(),
                        report.getReportDate(),
                        report.getReporter().getNickname()
                ))
                .toList();

        var ownedPosts = postRepository.findAllByUserId_IdOrderByPostedAtDesc(userId)
                .stream()
                .filter(post -> Boolean.TRUE.equals(post.getActive()))
                .toList();

        var authoredDrawings = drawingRepository.findActiveByCreatorId(userId);

        var authoredDrawingIds = authoredDrawings.stream()
                .map(drawing -> drawing.getId())
                .collect(java.util.stream.Collectors.toSet());

        var postIds = new java.util.LinkedHashSet<Long>();
        ownedPosts.forEach(post -> postIds.add(post.getId()));
        authoredDrawings.forEach(drawing -> postIds.add(drawing.getPost().getId()));

        var posts = postRepository.findAllById(postIds).stream()
                .filter(post -> Boolean.TRUE.equals(post.getActive()))
                .sorted(java.util.Comparator.comparing(
                        edu.w04ist.si041g.backend.post.Post::getPostedAt,
                        java.util.Comparator.reverseOrder()
                ))
                .map(post -> {
                    var layersById = new java.util.LinkedHashMap<Long, edu.w04ist.si041g.backend.drawing.Drawing>();

                    drawingRepository.findAllByPost_IdOrderByCreatedAtAsc(post.getId())
                            .stream()
                            .filter(drawing -> Boolean.TRUE)
                            .forEach(drawing -> layersById.put(drawing.getId(), drawing));

                    for (var authoredDrawing : authoredDrawings) {
                        if (!authoredDrawing.getPost().getId().equals(post.getId())) {
                            continue;
                        }

                        var visited = new java.util.HashSet<Long>();
                        var origin = authoredDrawing.getOrigin();

                        while (origin != null && visited.add(origin.getId())) {
                            if (Boolean.TRUE.equals(origin.getActive())) {
                                layersById.putIfAbsent(origin.getId(), origin);
                            }
                            origin = origin.getOrigin();
                        }
                    }

                    var drawings = layersById.values().stream()
                            .sorted(java.util.Comparator.comparing(
                                    edu.w04ist.si041g.backend.drawing.Drawing::getCreatedAt
                            ))
                            .map(drawing -> new ReportedUserDetailResponse.DrawingLayer(
                                    drawing.getId(),
                                    drawing.getOrigin() == null ? null : drawing.getOrigin().getId(),
                                    drawing.getUserId().getId(),
                                    drawing.getImagePath() == null
                                            ? null
                                            : storage.createSignedUrl(drawing.getImagePath()),
                                    drawing.getCreatedAt()
                            ))
                            .toList();

                    boolean containsReportedUserDrawing = drawings.stream()
                            .anyMatch(drawing -> authoredDrawingIds.contains(drawing.id()));

                    return new ReportedUserDetailResponse.ReportedPost(
                            post.getId(),
                            post.getPostedAt(),
                            post.getBackgroundImagePath() == null
                                    ? null
                                    : storage.createSignedUrl(post.getBackgroundImagePath()),
                            true,
                            containsReportedUserDrawing,
                            drawings
                    );
                })
                .toList();

        return new ReportedUserDetailResponse(profile, reports, posts);
    }
    @Transactional
    public void deleteReportsForUser(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND,
                    "User not found"
            );
        }
        reportRepository.deleteAllForReportedUser(userId);
    }

    public List<ReportedUserResponse> getReported() {
        return reportRepository.findAllReportedUsers();
    }
}
