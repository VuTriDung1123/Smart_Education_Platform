package com.sep.core_service.controller;

import java.time.LocalDateTime;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.sep.core_service.entity.Assignment;
import com.sep.core_service.entity.AssignmentSubmission;
import com.sep.core_service.entity.AttendanceRecord;
import com.sep.core_service.entity.AttendanceSession;
import com.sep.core_service.entity.Student;
import com.sep.core_service.exception.BadRequestException;
import com.sep.core_service.exception.ConflictException;
import com.sep.core_service.exception.ForbiddenException;
import com.sep.core_service.exception.ResourceNotFoundException;
import com.sep.core_service.repository.AssignmentRepository;
import com.sep.core_service.repository.AssignmentSubmissionRepository;
import com.sep.core_service.repository.AttendanceRecordRepository;
import com.sep.core_service.repository.AttendanceSessionRepository;
import com.sep.core_service.repository.EnrollmentRepository;
import com.sep.core_service.security.SecurityUtils;
import com.sep.core_service.service.FileUploadService;
import com.sep.core_service.service.GradeService;
import com.sep.core_service.service.IdentityProfileService;

@RestController
@RequestMapping("/api/students/actions")
@PreAuthorize("hasRole('STUDENT')")
public class StudentActionController {

    @Autowired private AssignmentRepository assignmentRepository;
    @Autowired private AssignmentSubmissionRepository submissionRepository;
    @Autowired private AttendanceSessionRepository sessionRepository;
    @Autowired private AttendanceRecordRepository recordRepository;
    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private IdentityProfileService identityProfileService;
    @Autowired private FileUploadService fileUploadService;
    @Autowired private GradeService gradeService;

    // ==========================================
    // 1. QUÉT MÃ QR ĐIỂM DANH (KIỂM TRA HẾT HẠN, NONCE, ENROLLMENT & CHỐNG TRÙNG)
    // ==========================================
    @PostMapping("/attendance/scan")
    @Transactional
    public ResponseEntity<Map<String, Object>> scanQrAttendance(@RequestBody Map<String, String> payload) {
        String qrData = payload.get("qrData");
        if (qrData == null || qrData.isBlank()) {
            throw new BadRequestException("Mã QR không được để trống!");
        }

        String[] parts = qrData.trim().split("_");
        if (parts.length < 4 || !"SEP".equals(parts[0]) || !"ATTENDANCE".equals(parts[1])) {
            throw new BadRequestException("Mã QR sai định dạng chuẩn SEP_ATTENDANCE!");
        }

        UUID classId;
        UUID sessionId;
        try {
            classId = UUID.fromString(parts[2]);
            sessionId = UUID.fromString(parts[3]);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Mã lớp hoặc phiên điểm danh trong mã QR không hợp lệ!");
        }
        String providedToken = parts.length >= 5 ? parts[4] : null;

        AttendanceSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Phiên điểm danh không tồn tại!"));

        if (!session.getCourseClass().getId().equals(classId)) {
            throw new BadRequestException("Mã QR không khớp với lớp học phần của phiên điểm danh!");
        }

        if (session.getQrToken() != null && !session.getQrToken().isBlank()) {
            if (providedToken == null || !session.getQrToken().equals(providedToken)) {
                throw new BadRequestException("Mã bảo mật QR không hợp lệ hoặc đã bị giả mạo!");
            }
        }

        if (session.getExpiresAt() != null && LocalDateTime.now().isAfter(session.getExpiresAt())) {
            throw new BadRequestException("Mã QR điểm danh đã hết hạn! Vui lòng yêu cầu giảng viên tạo mã mới.");
        }

        if (Boolean.TRUE.equals(session.getIsFaceRequired())) {
            throw new BadRequestException("Buổi điểm danh này yêu cầu xác thực Khuôn mặt AI. Vui lòng dùng tính năng Điểm danh khuôn mặt!");
        }

        Student student = identityProfileService.getOrCreateStudentByUserId(SecurityUtils.currentUserId());

        boolean isEnrolled = enrollmentRepository.existsByStudentIdAndCourseClassIdAndStatus(
                student.getId(), classId, "ENROLLED");
        if (!isEnrolled) {
            throw new ForbiddenException("Bạn chưa đăng ký lớp học phần này nên không thể điểm danh!");
        }

        if (recordRepository.existsBySessionIdAndStudentId(sessionId, student.getId())) {
            throw new ConflictException("Bạn đã điểm danh cho buổi học này rồi!");
        }

        AttendanceRecord record = new AttendanceRecord();
        record.setSession(session);
        record.setStudent(student);
        record.setFaceVerified(false);
        record.setStatus("PRESENT");
        recordRepository.save(record);

        return ResponseEntity.ok(Map.of(
                "message", "Điểm danh thành công! Hệ thống đã ghi nhận bạn CÓ MẶT.",
                "sessionId", sessionId.toString(),
                "status", "PRESENT"
        ));
    }

    @GetMapping("/classes/{classId}/attendance-history")
    public ResponseEntity<Map<String, Object>> getAttendanceHistory(@PathVariable UUID classId) {
        Student student = identityProfileService.getOrCreateStudentByUserId(SecurityUtils.currentUserId());
        if (!enrollmentRepository.existsByStudentIdAndCourseClassIdAndStatus(student.getId(), classId, "ENROLLED")) {
            throw new ForbiddenException("Bạn chưa đăng ký lớp học phần này!");
        }

        List<AttendanceSession> sessions = sessionRepository.findByCourseClassIdOrderBySessionDateDescCreatedAtDesc(classId);
        List<AttendanceRecord> myRecords = recordRepository.findByStudentIdAndSession_CourseClass_Id(student.getId(), classId);
        Map<UUID, AttendanceRecord> bySession = myRecords.stream()
                .collect(Collectors.toMap(r -> r.getSession().getId(), r -> r, (a, b) -> a));

        int presentCount = 0;
        int lateCount = 0;
        List<Map<String, Object>> history = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (AttendanceSession s : sessions) {
            AttendanceRecord rec = bySession.get(s.getId());
            String status = rec != null ? rec.getStatus() : "ABSENT";
            if ("PRESENT".equalsIgnoreCase(status)) presentCount++;
            else if ("LATE".equalsIgnoreCase(status)) lateCount++;

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("sessionId", s.getId());
            item.put("sessionDate", s.getSessionDate());
            item.put("createdAt", s.getCreatedAt());
            item.put("isFaceRequired", Boolean.TRUE.equals(s.getIsFaceRequired()));
            item.put("isActive", s.getExpiresAt() != null && now.isBefore(s.getExpiresAt()));
            item.put("status", status);
            item.put("faceVerified", rec != null && Boolean.TRUE.equals(rec.getFaceVerified()));
            history.add(item);
        }

        double rate = sessions.isEmpty() ? 100.0 : gradeService.round1(((presentCount + lateCount) * 100.0) / sessions.size());
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("totalSessions", sessions.size());
        res.put("presentCount", presentCount);
        res.put("lateCount", lateCount);
        res.put("absentCount", Math.max(0, sessions.size() - presentCount - lateCount));
        res.put("attendanceRate", rate);
        res.put("sessions", history);
        return ResponseEntity.ok(res);
    }

    // ==========================================
    // 2. XEM BÀI TẬP, NỘP LINK AN TOÀN & UPLOAD FILE BÀI LÀM
    // ==========================================
    @GetMapping("/classes/{classId}/assignments")
    public ResponseEntity<List<Map<String, Object>>> getClassAssignments(@PathVariable UUID classId) {
        Student student = identityProfileService.getOrCreateStudentByUserId(SecurityUtils.currentUserId());
        if (!enrollmentRepository.existsByStudentIdAndCourseClassIdAndStatus(student.getId(), classId, "ENROLLED")) {
            throw new ForbiddenException("Bạn chưa đăng ký lớp học phần này!");
        }

        List<Assignment> assignments = assignmentRepository.findByClassroomId(classId);
        List<Map<String, Object>> result = assignments.stream().map(a -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", a.getId().toString());
            map.put("title", a.getTitle());
            map.put("description", a.getDescription());
            map.put("fileUrl", a.getFileUrl());
            map.put("deadline", a.getDeadline() != null ? a.getDeadline().toString() : null);
            map.put("isLateSubmissionAllowed", !Boolean.FALSE.equals(a.getIsLateSubmissionAllowed()));
            map.put("latePenaltyPercentage", a.getLatePenaltyPercentage() != null ? a.getLatePenaltyPercentage() : 0.0);

            Optional<AssignmentSubmission> subOpt = submissionRepository.findByAssignmentIdAndStudentId(a.getId(), student.getId());
            if (subOpt.isPresent()) {
                AssignmentSubmission sub = subOpt.get();
                map.put("status", "SUBMITTED");
                map.put("submissionStatus", sub.getStatus());
                map.put("submissionFileUrl", sub.getFileUrl());
                map.put("submittedAt", sub.getSubmittedAt() != null ? sub.getSubmittedAt().toString() : null);
                map.put("version", sub.getVersion() != null ? sub.getVersion() : 1);
                map.put("score", sub.getScore());
                map.put("feedback", sub.getFeedback());
            } else {
                map.put("status", "PENDING");
                map.put("submissionStatus", "MISSING");
                map.put("submissionFileUrl", null);
                map.put("submittedAt", null);
                map.put("version", 0);
                map.put("score", null);
                map.put("feedback", null);
            }
            return map;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }

    @PostMapping("/assignments/{assignmentId}/submit")
    @Transactional
    public ResponseEntity<Map<String, Object>> submitAssignment(
            @PathVariable UUID assignmentId,
            @RequestBody Map<String, String> payload) {
        String safeUrl = fileUploadService.validateSafeHttpUrl(payload.get("fileUrl"));
        return saveSubmission(assignmentId, safeUrl);
    }

    @PostMapping("/assignments/{assignmentId}/submit-file")
    @Transactional
    public ResponseEntity<Map<String, Object>> submitAssignmentFile(
            @PathVariable UUID assignmentId,
            @RequestParam("file") MultipartFile file) {
        String uploadedUrl = fileUploadService.uploadDocument(file, "sep_assignment_submissions");
        return saveSubmission(assignmentId, uploadedUrl);
    }

    private ResponseEntity<Map<String, Object>> saveSubmission(UUID assignmentId, String fileUrl) {
        Student student = identityProfileService.getOrCreateStudentByUserId(SecurityUtils.currentUserId());
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài tập!"));

        boolean isEnrolled = enrollmentRepository.existsByStudentIdAndCourseClassIdAndStatus(
                student.getId(), assignment.getClassroom().getId(), "ENROLLED");
        if (!isEnrolled) {
            throw new ForbiddenException("Bạn chưa đăng ký lớp học phần này nên không thể nộp bài!");
        }

        LocalDateTime now = LocalDateTime.now();
        boolean isLate = assignment.getDeadline() != null && now.isAfter(assignment.getDeadline());
        if (isLate && Boolean.FALSE.equals(assignment.getIsLateSubmissionAllowed())) {
            throw new BadRequestException("Đã quá hạn nộp bài và giảng viên không cho phép nộp trễ!");
        }

        Optional<AssignmentSubmission> existingOpt = submissionRepository.findByAssignmentIdAndStudentId(assignmentId, student.getId());
        AssignmentSubmission submission;
        if (existingOpt.isPresent()) {
            submission = existingOpt.get();
            submission.setVersion((submission.getVersion() != null ? submission.getVersion() : 1) + 1);
        } else {
            submission = new AssignmentSubmission();
            submission.setAssignment(assignment);
            submission.setStudent(student);
            submission.setVersion(1);
        }

        submission.setFileUrl(fileUrl);
        submission.setSubmittedAt(now);
        submission.setStatus(isLate ? "LATE" : "ON_TIME");
        submissionRepository.save(submission);

        return ResponseEntity.ok(Map.of(
                "message", isLate ? "Đã nộp bài thành công (Trạng thái: Nộp trễ)!" : "Đã nộp bài thành công (Đúng hạn)!",
                "status", submission.getStatus(),
                "version", submission.getVersion(),
                "fileUrl", fileUrl
        ));
    }
}
