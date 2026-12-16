package com.sep.core_service.controller;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.sep.core_service.dto.lecturer.AssignmentRequest;
import com.sep.core_service.dto.lecturer.GradeSubmissionRequest;
import com.sep.core_service.dto.lecturer.GradeThesisRequest;
import com.sep.core_service.entity.Assignment;
import com.sep.core_service.entity.AssignmentSubmission;
import com.sep.core_service.entity.Classroom;
import com.sep.core_service.entity.Enrollment;
import com.sep.core_service.entity.ThesisRegistration;
import com.sep.core_service.entity.ThesisSubmission;
import com.sep.core_service.entity.ThesisTopic;
import com.sep.core_service.entity.User;
import com.sep.core_service.exception.BadRequestException;
import com.sep.core_service.exception.ConflictException;
import com.sep.core_service.exception.ForbiddenException;
import com.sep.core_service.exception.ResourceNotFoundException;
import com.sep.core_service.repository.AssignmentRepository;
import com.sep.core_service.repository.AssignmentSubmissionRepository;
import com.sep.core_service.repository.EnrollmentRepository;
import com.sep.core_service.repository.ThesisRegistrationRepository;
import com.sep.core_service.repository.ThesisSubmissionRepository;
import com.sep.core_service.repository.ThesisTopicRepository;
import com.sep.core_service.security.SecurityUtils;
import com.sep.core_service.service.ClassroomOwnershipService;
import com.sep.core_service.service.FileUploadService;
import com.sep.core_service.service.GradeService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/lecturer")
@PreAuthorize("hasAnyRole('LECTURER', 'ADMIN')")
public class LecturerAcademicController {

    @Autowired private ThesisTopicRepository thesisTopicRepository;
    @Autowired private ThesisRegistrationRepository thesisRegistrationRepository;
    @Autowired private ThesisSubmissionRepository thesisSubmissionRepository;
    @Autowired private AssignmentRepository assignmentRepository;
    @Autowired private AssignmentSubmissionRepository submissionRepository;
    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private ClassroomOwnershipService ownershipService;
    @Autowired private FileUploadService fileUploadService;
    @Autowired private GradeService gradeService;

    // ==========================================
    // 1. QUẢN LÝ BÀI TẬP (ASSIGNMENTS)
    // ==========================================
    @GetMapping("/classes/{classId}/assignments")
    public ResponseEntity<List<Map<String, Object>>> getAssignments(@PathVariable UUID classId) {
        ownershipService.getClassroomAndVerifyLecturer(classId);
        long totalEnrolled = enrollmentRepository.countByCourseClassIdAndStatus(classId, "ENROLLED");

        List<Map<String, Object>> result = assignmentRepository.findByClassroomId(classId).stream().map(a -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", a.getId());
            map.put("title", a.getTitle());
            map.put("description", a.getDescription());
            map.put("fileUrl", a.getFileUrl());
            map.put("deadline", a.getDeadline() != null ? a.getDeadline().toString() : null);
            map.put("isLateSubmissionAllowed", !Boolean.FALSE.equals(a.getIsLateSubmissionAllowed()));
            map.put("latePenaltyPercentage", a.getLatePenaltyPercentage() != null ? a.getLatePenaltyPercentage() : 0.0);
            map.put("submittedCount", submissionRepository.countByAssignmentId(a.getId()));
            map.put("totalStudents", totalEnrolled);
            return map;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }

    @PostMapping("/classes/{classId}/assignments")
    @Transactional
    public ResponseEntity<Map<String, Object>> createAssignment(
            @PathVariable UUID classId,
            @Valid @RequestBody AssignmentRequest req) {
        Classroom classroom = ownershipService.getClassroomAndVerifyLecturer(classId);

        Assignment assignment = new Assignment();
        assignment.setClassroom(classroom);
        assignment.setTitle(req.getTitle().trim());
        assignment.setDescription(req.getDescription() != null ? req.getDescription().trim() : null);
        assignment.setIsLateSubmissionAllowed(req.getIsLateSubmissionAllowed() != null ? req.getIsLateSubmissionAllowed() : true);
        assignment.setLatePenaltyPercentage(req.getLatePenaltyPercentage() != null ? req.getLatePenaltyPercentage() : 0.0);

        if (req.getFileUrl() != null && !req.getFileUrl().isBlank()) {
            assignment.setFileUrl(fileUploadService.validateSafeHttpUrl(req.getFileUrl()));
        }
        if (req.getDeadline() != null && !req.getDeadline().isBlank()) {
            assignment.setDeadline(parseFlexibleDateTime(req.getDeadline().trim()));
        }

        Assignment saved = assignmentRepository.save(assignment);
        return ResponseEntity.ok(Map.of(
                "id", saved.getId(),
                "message", "Đã giao bài tập thành công!"
        ));
    }

    @PostMapping("/classes/{classId}/assignments/upload-attachment")
    public ResponseEntity<Map<String, String>> uploadAssignmentAttachment(
            @PathVariable UUID classId,
            @RequestParam("file") MultipartFile file) {
        ownershipService.getClassroomAndVerifyLecturer(classId);
        String url = fileUploadService.uploadDocument(file, "sep_assignments");
        return ResponseEntity.ok(Map.of("fileUrl", url));
    }

    // ==========================================
    // 2. XEM CHI TIẾT BÀI NỘP & CHẤM ĐIỂM + NHẬN XÉT
    // ==========================================
    @GetMapping("/assignments/{assignmentId}/submissions")
    public ResponseEntity<Map<String, Object>> getAssignmentSubmissions(@PathVariable UUID assignmentId) {
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài tập!"));
        ownershipService.getClassroomAndVerifyLecturer(assignment.getClassroom().getId());

        List<Enrollment> enrollments = enrollmentRepository.findByCourseClassIdAndStatus(assignment.getClassroom().getId(), "ENROLLED");
        List<AssignmentSubmission> submissions = submissionRepository.findByAssignmentId(assignmentId);

        List<Map<String, Object>> result = new ArrayList<>();
        for (Enrollment e : enrollments) {
            User studentUser = e.getStudent().getUser();
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("studentId", studentUser.getId());
            map.put("studentCode", e.getStudent().getStudentCode() != null ? e.getStudent().getStudentCode() : "Chưa có MSSV");
            map.put("fullName", studentUser.getFullName());

            Optional<AssignmentSubmission> subOpt = submissions.stream()
                    .filter(s -> s.getStudent().getId().equals(e.getStudent().getId()))
                    .findFirst();

            if (subOpt.isPresent()) {
                AssignmentSubmission sub = subOpt.get();
                map.put("submissionId", sub.getId());
                map.put("status", sub.getStatus());
                map.put("fileUrl", sub.getFileUrl());
                map.put("submittedAt", sub.getSubmittedAt() != null ? sub.getSubmittedAt().toString() : null);
                map.put("version", sub.getVersion() != null ? sub.getVersion() : 1);
                map.put("score", sub.getScore());
                map.put("feedback", sub.getFeedback());
            } else {
                map.put("submissionId", null);
                map.put("status", "MISSING");
                map.put("fileUrl", null);
                map.put("submittedAt", null);
                map.put("version", 0);
                map.put("score", null);
                map.put("feedback", null);
            }
            result.add(map);
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("assignmentId", assignment.getId());
        response.put("assignmentTitle", assignment.getTitle());
        response.put("deadline", assignment.getDeadline() != null ? assignment.getDeadline().toString() : null);
        response.put("latePenaltyPercentage", assignment.getLatePenaltyPercentage() != null ? assignment.getLatePenaltyPercentage() : 0.0);
        response.put("submissions", result);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/submissions/{submissionId}/grade")
    @Transactional
    public ResponseEntity<Map<String, Object>> gradeSubmission(
            @PathVariable UUID submissionId,
            @Valid @RequestBody GradeSubmissionRequest req) {
        AssignmentSubmission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài nộp!"));
        ownershipService.getClassroomAndVerifyLecturer(submission.getAssignment().getClassroom().getId());

        double finalScore = req.getScore();
        if (Boolean.TRUE.equals(req.getApplyLatePenalty())
                && "LATE".equalsIgnoreCase(submission.getStatus())
                && submission.getAssignment().getLatePenaltyPercentage() != null
                && submission.getAssignment().getLatePenaltyPercentage() > 0) {
            double penalty = submission.getAssignment().getLatePenaltyPercentage() / 100.0;
            finalScore = Math.max(0.0, finalScore * (1.0 - penalty));
        }
        finalScore = gradeService.round1(finalScore);

        submission.setScore(finalScore);
        if (req.getFeedback() != null) {
            submission.setFeedback(req.getFeedback().trim());
        }
        submissionRepository.save(submission);

        return ResponseEntity.ok(Map.of(
                "message", "Đã lưu điểm và nhận xét thành công!",
                "score", finalScore
        ));
    }

    // ==========================================
    // 3. QUẢN LÝ ĐỒ ÁN / KHÓA LUẬN (THESIS — DỮ LIỆU THẬT 100%)
    // ==========================================
    @GetMapping("/theses")
    public ResponseEntity<List<Map<String, Object>>> getMyThesesFromToken() {
        return buildThesesResponse(SecurityUtils.currentUserId());
    }

    @GetMapping("/{lecturerId}/theses")
    public ResponseEntity<List<Map<String, Object>>> getMyTheses(@PathVariable UUID lecturerId) {
        UUID resolvedId = ownershipService.resolveAndVerifyLecturerId(lecturerId);
        return buildThesesResponse(resolvedId);
    }

    private ResponseEntity<List<Map<String, Object>>> buildThesesResponse(UUID lecturerId) {
        List<ThesisTopic> topics = thesisTopicRepository.findBySupervisorId(lecturerId);
        List<UUID> topicIds = topics.stream().map(ThesisTopic::getId).collect(Collectors.toList());

        Map<UUID, List<ThesisRegistration>> regsByTopic = topicIds.isEmpty() ? Map.of()
                : thesisRegistrationRepository.findByTopicIdIn(topicIds).stream()
                    .collect(Collectors.groupingBy(r -> r.getTopic().getId()));
        Map<UUID, List<ThesisSubmission>> subsByTopic = topicIds.isEmpty() ? Map.of()
                : thesisSubmissionRepository.findByTopicIdIn(topicIds).stream()
                    .collect(Collectors.groupingBy(s -> s.getTopic().getId()));

        List<Map<String, Object>> result = topics.stream().map(topic -> {
            List<ThesisRegistration> regs = regsByTopic.getOrDefault(topic.getId(), List.of());
            List<ThesisSubmission> subs = subsByTopic.getOrDefault(topic.getId(), List.of());

            List<Map<String, Object>> regList = regs.stream().map(r -> {
                ThesisSubmission matchingSub = subs.stream()
                        .filter(s -> s.getStudent().getId().equals(r.getStudent().getId()))
                        .findFirst().orElse(null);

                Map<String, Object> rm = new LinkedHashMap<>();
                rm.put("registrationId", r.getId());
                rm.put("studentId", r.getStudent().getId());
                rm.put("studentCode", r.getStudent().getStudentCode());
                rm.put("studentName", r.getStudent().getUser().getFullName());
                rm.put("studentEmail", r.getStudent().getUser().getEmail());
                rm.put("status", r.getStatus());
                rm.put("registeredAt", r.getRegisteredAt());
                rm.put("note", r.getNote());
                if (matchingSub != null) {
                    rm.put("submissionId", matchingSub.getId());
                    rm.put("fileUrl", matchingSub.getFileUrl());
                    rm.put("score", matchingSub.getScore());
                    rm.put("feedback", matchingSub.getFeedback());
                    rm.put("submittedAt", matchingSub.getSubmittedAt());
                }
                return rm;
            }).collect(Collectors.toList());

            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", topic.getId());
            map.put("title", topic.getTitle());
            map.put("registrations", regList);
            return map;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }

    @PutMapping("/theses/registrations/{registrationId}/status")
    @Transactional
    public ResponseEntity<Map<String, Object>> updateThesisRegistrationStatus(
            @PathVariable UUID registrationId,
            @RequestBody Map<String, String> payload) {
        ThesisRegistration reg = thesisRegistrationRepository.findById(registrationId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn đăng ký đồ án!"));

        verifyThesisSupervisor(reg.getTopic());

        String status = payload.get("status");
        if (status == null || (!status.equalsIgnoreCase("APPROVED") && !status.equalsIgnoreCase("REJECTED"))) {
            throw new BadRequestException("Trạng thái duyệt phải là APPROVED hoặc REJECTED!");
        }
        String normalized = status.toUpperCase();

        if ("APPROVED".equals(normalized)) {
            boolean anotherApproved = thesisRegistrationRepository.findByTopicId(reg.getTopic().getId()).stream()
                    .anyMatch(other -> !other.getId().equals(registrationId) && "APPROVED".equalsIgnoreCase(other.getStatus()));
            if (anotherApproved) {
                throw new ConflictException("Đề tài này đã duyệt một sinh viên khác!");
            }
        }

        reg.setStatus(normalized);
        if (payload.containsKey("note")) {
            reg.setNote(payload.get("note"));
        }
        thesisRegistrationRepository.save(reg);

        return ResponseEntity.ok(Map.of(
                "registrationId", reg.getId(),
                "status", reg.getStatus(),
                "message", "APPROVED".equals(normalized) ? "Đã duyệt sinh viên thực hiện đề tài!" : "Đã từ chối đăng ký đề tài!"
        ));
    }

    @PutMapping("/theses/submissions/{submissionId}/grade")
    @Transactional
    public ResponseEntity<Map<String, Object>> gradeThesisSubmission(
            @PathVariable UUID submissionId,
            @Valid @RequestBody GradeThesisRequest req) {
        ThesisSubmission sub = thesisSubmissionRepository.findById(submissionId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài nộp đồ án!"));
        verifyThesisSupervisor(sub.getTopic());

        sub.setScore(gradeService.round1(req.getScore()));
        sub.setFeedback(req.getFeedback() != null ? req.getFeedback().trim() : null);
        sub.setGradedAt(LocalDateTime.now());
        thesisSubmissionRepository.save(sub);

        return ResponseEntity.ok(Map.of(
                "submissionId", sub.getId(),
                "score", sub.getScore(),
                "message", "Đã lưu điểm và nhận xét Đồ án thành công!"
        ));
    }

    @PutMapping("/theses/{thesisId}/grade")
    @Transactional
    public ResponseEntity<Map<String, Object>> gradeThesisByTopic(
            @PathVariable UUID thesisId,
            @Valid @RequestBody GradeThesisRequest req) {
        ThesisTopic topic = thesisTopicRepository.findById(thesisId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đề tài đồ án!"));
        verifyThesisSupervisor(topic);

        List<ThesisSubmission> subs = thesisSubmissionRepository.findByTopicId(thesisId);
        if (subs.isEmpty()) {
            throw new BadRequestException("Sinh viên chưa nộp báo cáo đồ án cho đề tài này!");
        }
        ThesisSubmission sub = subs.get(0);
        sub.setScore(gradeService.round1(req.getScore()));
        sub.setFeedback(req.getFeedback() != null ? req.getFeedback().trim() : null);
        sub.setGradedAt(LocalDateTime.now());
        thesisSubmissionRepository.save(sub);

        return ResponseEntity.ok(Map.of(
                "submissionId", sub.getId(),
                "score", sub.getScore(),
                "message", "Đã cập nhật điểm và nhận xét Đồ án thành công!"
        ));
    }

    private void verifyThesisSupervisor(ThesisTopic topic) {
        if (SecurityUtils.isAdmin()) return;
        UUID currentId = SecurityUtils.currentUserId();
        if (topic.getSupervisor() == null || !topic.getSupervisor().getId().equals(currentId)) {
            throw new ForbiddenException("Bạn không phải giảng viên hướng dẫn của đề tài này!");
        }
    }

    private LocalDateTime parseFlexibleDateTime(String raw) {
        try {
            return LocalDateTime.parse(raw);
        } catch (Exception ignored) {}
        try {
            return OffsetDateTime.parse(raw).toLocalDateTime();
        } catch (Exception ignored) {}
        throw new BadRequestException("Định dạng thời gian hạn chót không hợp lệ (cần dạng yyyy-MM-ddTHH:mm)!");
    }
}
