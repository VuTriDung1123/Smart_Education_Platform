package com.sep.core_service.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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

import com.sep.core_service.entity.AttendanceRecord;
import com.sep.core_service.entity.AttendanceSession;
import com.sep.core_service.entity.Classroom;
import com.sep.core_service.entity.Enrollment;
import com.sep.core_service.entity.GradeScore;
import com.sep.core_service.exception.BadRequestException;
import com.sep.core_service.exception.ResourceNotFoundException;
import com.sep.core_service.repository.AttendanceRecordRepository;
import com.sep.core_service.repository.AttendanceSessionRepository;
import com.sep.core_service.repository.EnrollmentRepository;
import com.sep.core_service.repository.GradeScoreRepository;
import com.sep.core_service.service.ClassroomOwnershipService;
import com.sep.core_service.service.GradeService;
import com.sep.core_service.service.QrCodeService;

@RestController
@RequestMapping("/api/lecturer/advanced")
@PreAuthorize("hasAnyRole('LECTURER', 'ADMIN')")
public class LecturerAdvancedController {

    @Autowired private AttendanceSessionRepository sessionRepository;
    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private GradeScoreRepository gradeScoreRepository;
    @Autowired private AttendanceRecordRepository recordRepository;
    @Autowired private ClassroomOwnershipService ownershipService;
    @Autowired private QrCodeService qrCodeService;
    @Autowired private GradeService gradeService;

    @PostMapping("/classes/{classId}/qr-attendance")
    @Transactional
    public ResponseEntity<Map<String, Object>> createQrAttendance(
            @PathVariable UUID classId,
            @RequestParam(defaultValue = "false") boolean requireFace,
            @RequestParam(defaultValue = "60") int durationSeconds) {
        Classroom classroom = ownershipService.getClassroomAndVerifyLecturer(classId);

        int safeDuration = Math.max(30, Math.min(durationSeconds, 600));
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = now.plusSeconds(safeDuration);
        String qrToken = UUID.randomUUID().toString().replace("-", "").substring(0, 16);

        AttendanceSession session = new AttendanceSession();
        session.setCourseClass(classroom);
        session.setSessionDate(LocalDate.now());
        session.setIsFaceRequired(requireFace);
        session.setExpiresAt(expiresAt);
        session.setQrToken(qrToken);
        session = sessionRepository.save(session);

        String qrData = "SEP_ATTENDANCE_" + classId + "_" + session.getId() + "_" + qrToken;
        String qrDataUri = qrCodeService.generateQrDataUri(qrData, 350, 350);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("sessionId", session.getId().toString());
        response.put("qrData", qrData);
        response.put("qrUrl", qrDataUri);
        response.put("isFaceRequired", requireFace);
        response.put("expiresAt", expiresAt.toString());
        response.put("expiresIn", safeDuration);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/classes/{classId}/attendance-sessions")
    public ResponseEntity<List<Map<String, Object>>> getClassAttendanceSessions(@PathVariable UUID classId) {
        ownershipService.getClassroomAndVerifyLecturer(classId);

        List<Enrollment> enrolled = enrollmentRepository.findByCourseClassIdAndStatus(classId, "ENROLLED");
        List<AttendanceSession> sessions = sessionRepository.findByCourseClassIdOrderBySessionDateDescCreatedAtDesc(classId);
        List<UUID> sessionIds = sessions.stream().map(AttendanceSession::getId).collect(Collectors.toList());
        Map<UUID, List<AttendanceRecord>> recordsBySession = sessionIds.isEmpty() ? Map.of()
                : recordRepository.findBySessionIdIn(sessionIds).stream()
                    .collect(Collectors.groupingBy(r -> r.getSession().getId()));

        LocalDateTime now = LocalDateTime.now();
        List<Map<String, Object>> result = new ArrayList<>();
        for (AttendanceSession s : sessions) {
            List<AttendanceRecord> recs = recordsBySession.getOrDefault(s.getId(), List.of());
            Map<UUID, AttendanceRecord> recByStudent = recs.stream()
                    .collect(Collectors.toMap(r -> r.getStudent().getId(), r -> r, (a, b) -> a));

            int presentCount = 0;
            int lateCount = 0;
            List<Map<String, Object>> studentStatuses = new ArrayList<>();
            for (Enrollment e : enrolled) {
                AttendanceRecord rec = recByStudent.get(e.getStudent().getId());
                String status = rec != null ? rec.getStatus() : "ABSENT";
                if ("PRESENT".equalsIgnoreCase(status)) presentCount++;
                else if ("LATE".equalsIgnoreCase(status)) lateCount++;

                Map<String, Object> sm = new LinkedHashMap<>();
                sm.put("studentId", e.getStudent().getId());
                sm.put("studentCode", e.getStudent().getStudentCode());
                sm.put("fullName", e.getStudent().getUser().getFullName());
                sm.put("status", status);
                sm.put("faceVerified", rec != null && Boolean.TRUE.equals(rec.getFaceVerified()));
                studentStatuses.add(sm);
            }

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("sessionId", s.getId());
            m.put("sessionDate", s.getSessionDate());
            m.put("createdAt", s.getCreatedAt());
            m.put("expiresAt", s.getExpiresAt());
            m.put("isExpired", s.getExpiresAt() != null && now.isAfter(s.getExpiresAt()));
            m.put("isFaceRequired", Boolean.TRUE.equals(s.getIsFaceRequired()));
            m.put("totalStudents", enrolled.size());
            m.put("presentCount", presentCount);
            m.put("lateCount", lateCount);
            m.put("absentCount", Math.max(0, enrolled.size() - presentCount - lateCount));
            m.put("records", studentStatuses);
            result.add(m);
        }
        return ResponseEntity.ok(result);
    }

    @PutMapping("/sessions/{sessionId}/records/{studentId}")
    @Transactional
    public ResponseEntity<Map<String, Object>> updateAttendanceManually(
            @PathVariable UUID sessionId,
            @PathVariable UUID studentId,
            @RequestBody Map<String, String> payload) {
        AttendanceSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên điểm danh!"));
        ownershipService.getClassroomAndVerifyLecturer(session.getCourseClass().getId());

        Enrollment enrollment = enrollmentRepository.findByStudentIdAndCourseClassId(studentId, session.getCourseClass().getId())
                .filter(e -> "ENROLLED".equals(e.getStatus()))
                .orElseThrow(() -> new ResourceNotFoundException("Sinh viên không thuộc lớp học phần này!"));

        String status = payload.get("status");
        if (status == null || (!status.equalsIgnoreCase("PRESENT") && !status.equalsIgnoreCase("LATE") && !status.equalsIgnoreCase("ABSENT"))) {
            throw new BadRequestException("Trạng thái điểm danh chỉ chấp nhận PRESENT, LATE hoặc ABSENT!");
        }

        AttendanceRecord record = recordRepository.findBySessionIdAndStudentId(sessionId, studentId)
                .orElseGet(() -> {
                    AttendanceRecord r = new AttendanceRecord();
                    r.setSession(session);
                    r.setStudent(enrollment.getStudent());
                    r.setFaceVerified(false);
                    return r;
                });
        record.setStatus(status.toUpperCase());
        recordRepository.save(record);

        return ResponseEntity.ok(Map.of(
                "message", "Đã cập nhật trạng thái điểm danh!",
                "status", record.getStatus()
        ));
    }

    @GetMapping("/classes/{classId}/analytics")
    public ResponseEntity<Map<String, Object>> getClassAnalytics(@PathVariable UUID classId) {
        ownershipService.getClassroomAndVerifyLecturer(classId);

        List<Enrollment> enrollments = enrollmentRepository.findByCourseClassIdAndStatus(classId, "ENROLLED");
        List<UUID> enrollmentIds = enrollments.stream().map(Enrollment::getId).collect(Collectors.toList());
        Map<UUID, List<GradeScore>> scoresByEnrollment = enrollmentIds.isEmpty() ? Map.of()
                : gradeScoreRepository.findByEnrollmentIdIn(enrollmentIds).stream()
                    .collect(Collectors.groupingBy(gs -> gs.getEnrollment().getId()));

        List<AttendanceSession> sessions = sessionRepository.findByCourseClassId(classId);
        List<UUID> sessionIds = sessions.stream().map(AttendanceSession::getId).collect(Collectors.toList());
        List<AttendanceRecord> allRecords = sessionIds.isEmpty() ? List.of() : recordRepository.findBySessionIdIn(sessionIds);

        Map<UUID, Long> attendedByStudent = new HashMap<>();
        int presentOrLateSlots = 0;
        for (AttendanceRecord r : allRecords) {
            if ("PRESENT".equalsIgnoreCase(r.getStatus()) || "LATE".equalsIgnoreCase(r.getStatus())) {
                presentOrLateSlots++;
                attendedByStudent.merge(r.getStudent().getId(), 1L, Long::sum);
            }
        }

        int yeu = 0, tb = 0, kha = 0, gioi = 0, ungraded = 0;
        double sumScore = 0;
        int gradedCount = 0;
        List<Map<String, Object>> riskStudentList = new ArrayList<>();

        int totalSessions = sessions.size();

        for (Enrollment e : enrollments) {
            List<GradeScore> scores = scoresByEnrollment.getOrDefault(e.getId(), List.of());

            Double weightedScore = null;
            if (!scores.isEmpty()) {
                double weightSum = 0.0;
                double rawSum = 0.0;
                for (GradeScore gs : scores) {
                    if (gs.getComponent() != null && gs.getComponent().getWeight() != null && gs.getScore() != null) {
                        rawSum += gs.getScore() * gs.getComponent().getWeight();
                        weightSum += gs.getComponent().getWeight();
                    }
                }
                if (weightSum > 0) {
                    // Normalize if only partial components exist so 8.0 process isn't misclassified as 3.2 F
                    weightedScore = gradeService.round1(rawSum / weightSum);
                }
            }

            if (weightedScore == null) {
                ungraded++;
            } else {
                sumScore += weightedScore;
                gradedCount++;
                if (weightedScore < 4.0) yeu++;
                else if (weightedScore < 6.0) tb++;
                else if (weightedScore < 8.0) kha++;
                else gioi++;
            }

            double absenceRate = 0.0;
            if (totalSessions > 0) {
                long attended = attendedByStudent.getOrDefault(e.getStudent().getId(), 0L);
                long absent = Math.max(0, totalSessions - attended);
                absenceRate = gradeService.round1((absent * 100.0) / totalSessions);
            }

            boolean lowGrade = weightedScore != null && weightedScore < 4.0;
            boolean highAbsence = totalSessions > 0 && absenceRate > 20.0;
            if (lowGrade || highAbsence) {
                List<String> reasons = new ArrayList<>();
                if (lowGrade) reasons.add("Điểm dưới 4.0 (" + weightedScore + ")");
                if (highAbsence) reasons.add("Vắng " + absenceRate + "% buổi học");
                Map<String, Object> risk = new LinkedHashMap<>();
                risk.put("studentId", e.getStudent().getId());
                risk.put("studentCode", e.getStudent().getStudentCode());
                risk.put("fullName", e.getStudent().getUser().getFullName());
                risk.put("currentScore", weightedScore);
                risk.put("absenceRate", absenceRate);
                risk.put("reason", String.join(" & ", reasons));
                riskStudentList.add(risk);
            }
        }

        int totalSlots = totalSessions * enrollments.size();
        int presentPercent = 100;
        int absentPercent = 0;
        if (totalSlots > 0) {
            presentPercent = (int) Math.round((presentOrLateSlots * 100.0) / totalSlots);
            presentPercent = Math.max(0, Math.min(100, presentPercent));
            absentPercent = 100 - presentPercent;
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("totalStudents", enrollments.size());
        data.put("gradedStudents", gradedCount);
        data.put("ungradedStudents", ungraded);
        data.put("totalSessions", totalSessions);
        data.put("averageScore", gradedCount > 0 ? gradeService.round1(sumScore / gradedCount) : 0.0);
        data.put("scoreDistribution", Arrays.asList(
                Map.of("name", "Yếu (<4)", "count", yeu),
                Map.of("name", "TB (4-6)", "count", tb),
                Map.of("name", "Khá (6-8)", "count", kha),
                Map.of("name", "Giỏi (>=8)", "count", gioi)
        ));
        data.put("attendanceRate", Arrays.asList(
                Map.of("name", "Có mặt", "value", presentPercent, "fill", "#28a745"),
                Map.of("name", "Vắng mặt", "value", absentPercent, "fill", "#dc3545")
        ));
        data.put("riskStudents", riskStudentList.size());
        data.put("riskStudentList", riskStudentList);
        return ResponseEntity.ok(data);
    }
}
