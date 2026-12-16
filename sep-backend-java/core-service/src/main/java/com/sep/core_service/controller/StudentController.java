package com.sep.core_service.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sep.core_service.entity.AttendanceRecord;
import com.sep.core_service.entity.Classroom;
import com.sep.core_service.entity.Enrollment;
import com.sep.core_service.entity.GradeScore;
import com.sep.core_service.entity.Student;
import com.sep.core_service.entity.StudentSubjectGrade;
import com.sep.core_service.exception.ForbiddenException;
import com.sep.core_service.repository.AnnouncementRepository;
import com.sep.core_service.repository.AttendanceRecordRepository;
import com.sep.core_service.repository.AttendanceSessionRepository;
import com.sep.core_service.repository.EnrollmentRepository;
import com.sep.core_service.repository.GradeScoreRepository;
import com.sep.core_service.repository.StudentSubjectGradeRepository;
import com.sep.core_service.security.SecurityUtils;
import com.sep.core_service.service.GradeService;
import com.sep.core_service.service.IdentityProfileService;

@RestController
@RequestMapping("/api/students")
@PreAuthorize("hasRole('STUDENT')")
public class StudentController {

    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private GradeScoreRepository gradeScoreRepository;
    @Autowired private AnnouncementRepository announcementRepository;
    @Autowired private StudentSubjectGradeRepository studentSubjectGradeRepository;
    @Autowired private AttendanceSessionRepository attendanceSessionRepository;
    @Autowired private AttendanceRecordRepository attendanceRecordRepository;
    @Autowired private IdentityProfileService identityProfileService;
    @Autowired private GradeService gradeService;

    @GetMapping("/my-classes")
    public ResponseEntity<List<Map<String, Object>>> getMyClasses() {
        Student student = identityProfileService.getOrCreateStudentByUserId(SecurityUtils.currentUserId());

        List<Enrollment> enrollments = enrollmentRepository.findByStudent_User_IdAndStatus(student.getId(), "ENROLLED");
        List<Map<String, Object>> result = enrollments.stream().map(e -> {
            Classroom c = e.getCourseClass();
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("classId", c.getId());
            map.put("classCode", c.getClassCode());
            map.put("subjectCode", c.getSubject().getSubjectCode());
            map.put("subjectName", c.getSubject().getName());
            map.put("credits", c.getSubject().getCredits());
            map.put("lecturerName", c.getLecturer() != null ? c.getLecturer().getFullName() : "Chưa phân công");
            map.put("semester", c.getSemester());
            map.put("academicYear", c.getAcademicYear());
            map.put("room", c.getRoom());
            map.put("dayOfWeek", c.getDayOfWeek());
            map.put("session", c.getSession());
            map.put("tiet", c.getTiet());
            map.put("time", c.getTime());
            map.put("isLocked", Boolean.TRUE.equals(c.getIsLocked()));
            return map;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }

    @GetMapping("/classes/{classId}/grades")
    public ResponseEntity<Map<String, Object>> getMyGrades(@PathVariable UUID classId) {
        Student student = identityProfileService.getOrCreateStudentByUserId(SecurityUtils.currentUserId());

        Optional<Enrollment> currentEnrollment = enrollmentRepository.findByStudentIdAndCourseClassId(student.getId(), classId)
                .filter(e -> "ENROLLED".equals(e.getStatus()));
        if (currentEnrollment.isEmpty()) {
            throw new ForbiddenException("Bạn chưa đăng ký lớp học phần này!");
        }

        Double processScore = null;
        Double finalScore = null;
        List<GradeScore> scores = gradeScoreRepository.findByEnrollmentId(currentEnrollment.get().getId());
        for (GradeScore gs : scores) {
            if (gs.getComponent() == null || gs.getComponent().getName() == null) continue;
            String name = gs.getComponent().getName().toUpperCase();
            if (name.contains("QUÁ TRÌNH") || name.contains("CHUYÊN CẦN")) processScore = gs.getScore();
            else if (name.contains("THI") || name.contains("CUỐI KỲ")) finalScore = gs.getScore();
        }

        Double totalScore = null;
        String gradeLetter = null;
        String status = "Chưa tổng kết";
        if (processScore != null && finalScore != null) {
            totalScore = gradeService.calculateFinalScore(scores);
            gradeLetter = gradeService.convertToGradeLetter(totalScore);
            status = gradeService.isPassing(totalScore) ? "Đạt" : "Học lại";
        }

        Map<String, Object> grades = new LinkedHashMap<>();
        grades.put("processScore", processScore);
        grades.put("finalScore", finalScore);
        grades.put("totalScore", totalScore);
        grades.put("gradeLetter", gradeLetter);
        grades.put("status", status);
        grades.put("isLocked", Boolean.TRUE.equals(currentEnrollment.get().getCourseClass().getIsLocked()));
        return ResponseEntity.ok(grades);
    }

    @GetMapping("/classes/{classId}/announcements")
    public ResponseEntity<List<Map<String, Object>>> getAnnouncements(@PathVariable UUID classId) {
        Student student = identityProfileService.getOrCreateStudentByUserId(SecurityUtils.currentUserId());
        boolean isEnrolled = enrollmentRepository.existsByStudentIdAndCourseClassIdAndStatus(student.getId(), classId, "ENROLLED");
        if (!isEnrolled) {
            throw new ForbiddenException("Bạn chưa đăng ký lớp học phần này!");
        }

        List<Map<String, Object>> result = announcementRepository.findByClassroomIdOrderByCreatedAtDesc(classId).stream()
                .map(a -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", a.getId());
                    m.put("title", a.getTitle());
                    m.put("content", a.getContent());
                    m.put("senderName", a.getSender() != null ? a.getSender().getFullName() : "Giảng viên");
                    m.put("createdAt", a.getCreatedAt());
                    return m;
                }).collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> getDashboard() {
        Student student = identityProfileService.getOrCreateStudentByUserId(SecurityUtils.currentUserId());
        List<StudentSubjectGrade> grades = studentSubjectGradeRepository.findByStudentId(student.getId());
        GradeService.AcademicMetrics metrics = gradeService.computeMetrics(grades);

        // Radar data computed from best attempt per subject (skipping null scores)
        Map<String, double[]> categoryStats = new HashMap<>();
        for (StudentSubjectGrade g : metrics.getBestBySubject().values()) {
            if (g.getScore10() == null || g.getSubject() == null) continue;
            String category = g.getSubject().getCategory();
            if (category == null || category.isBlank()) category = "Khác";
            categoryStats.computeIfAbsent(category, k -> new double[]{0.0, 0.0});
            categoryStats.get(category)[0] += g.getScore10();
            categoryStats.get(category)[1] += 1.0;
        }

        List<Map<String, Object>> radarData = new ArrayList<>();
        if (categoryStats.isEmpty()) {
            radarData.add(Map.of("subject", "Chưa có dữ liệu", "A", 0, "fullMark", 100));
        } else {
            for (Map.Entry<String, double[]> entry : categoryStats.entrySet()) {
                double avg10 = entry.getValue()[1] > 0 ? (entry.getValue()[0] / entry.getValue()[1]) : 0.0;
                radarData.add(Map.of("subject", entry.getKey(), "A", Math.round(avg10 * 10), "fullMark", 100));
            }
        }

        // Compute real attendance rate across currently enrolled classes
        List<Enrollment> activeEnrollments = enrollmentRepository.findByStudent_User_IdAndStatus(student.getId(), "ENROLLED");
        long totalSessions = 0;
        long attendedSessions = 0;
        for (Enrollment e : activeEnrollments) {
            UUID classId = e.getCourseClass().getId();
            long sessionsInClass = attendanceSessionRepository.countByCourseClassId(classId);
            totalSessions += sessionsInClass;
            if (sessionsInClass > 0) {
                List<AttendanceRecord> recs = attendanceRecordRepository.findByStudentIdAndSession_CourseClass_Id(student.getId(), classId);
                attendedSessions += recs.stream()
                        .filter(r -> "PRESENT".equalsIgnoreCase(r.getStatus()) || "LATE".equalsIgnoreCase(r.getStatus()))
                        .count();
            }
        }
        double attendanceRate = totalSessions > 0 ? gradeService.round1((attendedSessions * 100.0) / totalSessions) : 100.0;

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("gpa", metrics.getGpa4());
        data.put("gpa10", metrics.getGpa10());
        data.put("credits", metrics.getPassedCredits());
        data.put("requiredCredits", 120);
        data.put("classification", metrics.getClassification());
        data.put("enrolledClassCount", activeEnrollments.size());
        data.put("attendanceRate", attendanceRate);
        data.put("radarData", radarData);
        return ResponseEntity.ok(data);
    }
}
