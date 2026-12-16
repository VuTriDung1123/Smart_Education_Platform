package com.sep.core_service.controller;

import java.util.ArrayList;
import java.util.Comparator;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sep.core_service.dto.lecturer.BulkGradeItemRequest;
import com.sep.core_service.entity.Assignment;
import com.sep.core_service.entity.Classroom;
import com.sep.core_service.entity.Enrollment;
import com.sep.core_service.entity.GradeComponent;
import com.sep.core_service.entity.GradeScore;
import com.sep.core_service.entity.User;
import com.sep.core_service.exception.BadRequestException;
import com.sep.core_service.exception.ResourceNotFoundException;
import com.sep.core_service.repository.AssignmentRepository;
import com.sep.core_service.repository.AssignmentSubmissionRepository;
import com.sep.core_service.repository.ClassroomRepository;
import com.sep.core_service.repository.EnrollmentRepository;
import com.sep.core_service.repository.GradeComponentRepository;
import com.sep.core_service.repository.GradeScoreRepository;
import com.sep.core_service.repository.ThesisTopicRepository;
import com.sep.core_service.security.SecurityUtils;
import com.sep.core_service.service.ClassroomOwnershipService;
import com.sep.core_service.service.GradeService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/lecturer")
@PreAuthorize("hasAnyRole('LECTURER', 'ADMIN')")
public class LecturerController {

    public static final String COMP_PROCESS = "ĐIỂM QUÁ TRÌNH";
    public static final String COMP_FINAL = "ĐIỂM THI CUỐI KỲ";

    @Autowired private ClassroomRepository classroomRepository;
    @Autowired private GradeScoreRepository gradeScoreRepository;
    @Autowired private GradeComponentRepository componentRepository;
    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private AssignmentRepository assignmentRepository;
    @Autowired private AssignmentSubmissionRepository submissionRepository;
    @Autowired private ThesisTopicRepository thesisTopicRepository;
    @Autowired private ClassroomOwnershipService ownershipService;
    @Autowired private GradeService gradeService;

    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> getLecturerDashboard() {
        UUID lecturerId = SecurityUtils.currentUserId();
        List<Classroom> myClasses = classroomRepository.findByLecturerId(lecturerId);
        List<UUID> classIds = myClasses.stream().map(Classroom::getId).collect(Collectors.toList());

        int totalStudents = 0;
        int lockedClasses = 0;
        List<Map<String, Object>> classSummaries = new ArrayList<>();
        for (Classroom c : myClasses) {
            long count = enrollmentRepository.countByCourseClassIdAndStatus(c.getId(), "ENROLLED");
            totalStudents += (int) count;
            if (Boolean.TRUE.equals(c.getIsLocked())) lockedClasses++;
            Map<String, Object> m = toClassSummary(c, (int) count);
            classSummaries.add(m);
        }

        List<Assignment> assignments = classIds.isEmpty() ? List.of() : assignmentRepository.findByClassroomIdIn(classIds);
        List<UUID> assignmentIds = assignments.stream().map(Assignment::getId).collect(Collectors.toList());
        long pendingToGrade = assignmentIds.isEmpty() ? 0 : submissionRepository.countByAssignmentIdInAndScoreIsNull(assignmentIds);
        int thesesCount = thesisTopicRepository.findBySupervisorId(lecturerId).size();

        Map<String, Object> dashboard = new LinkedHashMap<>();
        dashboard.put("totalClasses", myClasses.size());
        dashboard.put("totalStudents", totalStudents);
        dashboard.put("lockedClasses", lockedClasses);
        dashboard.put("totalAssignments", assignments.size());
        dashboard.put("pendingSubmissionsToGrade", pendingToGrade);
        dashboard.put("supervisedTheses", thesesCount);
        dashboard.put("classes", classSummaries);
        return ResponseEntity.ok(dashboard);
    }

    @GetMapping("/my-classes")
    public ResponseEntity<List<Map<String, Object>>> getMyClassesFromToken() {
        return getMyClassesInternal(SecurityUtils.currentUserId());
    }

    @GetMapping("/{lecturerId}/my-classes")
    public ResponseEntity<List<Map<String, Object>>> getMyClasses(@PathVariable UUID lecturerId) {
        UUID resolvedId = ownershipService.resolveAndVerifyLecturerId(lecturerId);
        return getMyClassesInternal(resolvedId);
    }

    private ResponseEntity<List<Map<String, Object>>> getMyClassesInternal(UUID lecturerId) {
        List<Map<String, Object>> result = classroomRepository.findByLecturerId(lecturerId).stream().map(c -> {
            int count = (int) enrollmentRepository.countByCourseClassIdAndStatus(c.getId(), "ENROLLED");
            return toClassSummary(c, count);
        }).collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    @GetMapping("/classes/{classId}/students")
    public ResponseEntity<List<Map<String, Object>>> getStudentsInClass(@PathVariable UUID classId) {
        Classroom classroom = ownershipService.getClassroomAndVerifyLecturer(classId);

        List<Enrollment> enrollments = enrollmentRepository.findByCourseClassIdAndStatus(classId, "ENROLLED");
        List<UUID> enrollmentIds = enrollments.stream().map(Enrollment::getId).collect(Collectors.toList());
        Map<UUID, List<GradeScore>> scoresByEnrollment = enrollmentIds.isEmpty() ? Map.of()
                : gradeScoreRepository.findByEnrollmentIdIn(enrollmentIds).stream()
                    .collect(Collectors.groupingBy(gs -> gs.getEnrollment().getId()));

        List<Map<String, Object>> studentsData = new ArrayList<>();
        for (Enrollment e : enrollments) {
            User user = e.getStudent().getUser();
            Map<String, Object> sMap = new LinkedHashMap<>();
            sMap.put("studentId", user.getId());
            sMap.put("studentCode", e.getStudent().getStudentCode() != null ? e.getStudent().getStudentCode() : "Chưa có MSSV");
            sMap.put("fullName", user.getFullName());
            sMap.put("email", user.getEmail());

            Double processScore = null;
            Double finalScore = null;

            List<GradeScore> scores = scoresByEnrollment.getOrDefault(e.getId(), List.of());
            for (GradeScore gs : scores) {
                if (gs.getComponent() == null || gs.getComponent().getName() == null) continue;
                String name = gs.getComponent().getName().toUpperCase();
                if (name.contains("QUÁ TRÌNH") || name.contains("CHUYÊN CẦN")) {
                    processScore = gs.getScore();
                } else if (name.contains("THI") || name.contains("CUỐI KỲ")) {
                    finalScore = gs.getScore();
                }
            }

            Double totalScore = null;
            String gradeLetter = null;
            if (processScore != null && finalScore != null) {
                totalScore = gradeService.calculateFinalScore(scores);
                gradeLetter = gradeService.convertToGradeLetter(totalScore);
            }

            sMap.put("processScore", processScore);
            sMap.put("finalScore", finalScore);
            sMap.put("totalScore", totalScore);
            sMap.put("gradeLetter", gradeLetter);
            sMap.put("isLocked", Boolean.TRUE.equals(classroom.getIsLocked()));
            studentsData.add(sMap);
        }

        studentsData.sort(Comparator.comparing(m -> String.valueOf(m.get("studentCode"))));
        return ResponseEntity.ok(studentsData);
    }

    @PostMapping("/classes/{classId}/students/{studentId}/grades")
    @Transactional
    public ResponseEntity<Map<String, String>> saveGrades(
            @PathVariable UUID classId,
            @PathVariable UUID studentId,
            @RequestBody Map<String, Double> payload) {
        Classroom classroom = ownershipService.getClassroomAndVerifyLecturer(classId);
        if (Boolean.TRUE.equals(classroom.getIsLocked())) {
            throw new BadRequestException("Bảng điểm của lớp này đã bị khóa, không thể chỉnh sửa!");
        }

        Enrollment enrollment = enrollmentRepository.findByStudentIdAndCourseClassId(studentId, classId)
                .filter(e -> "ENROLLED".equals(e.getStatus()))
                .orElseThrow(() -> new ResourceNotFoundException("Sinh viên không thuộc lớp học phần này!"));

        Double pScore = payload.get("processScore");
        Double fScore = payload.get("finalScore");
        validateScoreRange(pScore, "Điểm quá trình");
        validateScoreRange(fScore, "Điểm thi");

        GradeComponent processComp = getOrCreateComponent(COMP_PROCESS, 0.4);
        GradeComponent finalComp = getOrCreateComponent(COMP_FINAL, 0.6);

        saveOrUpdateGrade(enrollment, processComp, pScore);
        saveOrUpdateGrade(enrollment, finalComp, fScore);

        return ResponseEntity.ok(Map.of("message", "Cập nhật điểm thành công!"));
    }

    @PostMapping("/classes/{classId}/grades/bulk")
    @Transactional
    public ResponseEntity<Map<String, Object>> saveBulkGrades(
            @PathVariable UUID classId,
            @Valid @RequestBody List<BulkGradeItemRequest> items) {
        Classroom classroom = ownershipService.getClassroomAndVerifyLecturer(classId);
        if (Boolean.TRUE.equals(classroom.getIsLocked())) {
            throw new BadRequestException("Bảng điểm của lớp này đã bị khóa, không thể chỉnh sửa!");
        }

        GradeComponent processComp = getOrCreateComponent(COMP_PROCESS, 0.4);
        GradeComponent finalComp = getOrCreateComponent(COMP_FINAL, 0.6);

        Map<UUID, Enrollment> enrolledMap = enrollmentRepository.findByCourseClassIdAndStatus(classId, "ENROLLED").stream()
                .collect(Collectors.toMap(e -> e.getStudent().getId(), e -> e, (a, b) -> a));

        int updatedStudents = 0;
        for (BulkGradeItemRequest item : items) {
            Enrollment enrollment = enrolledMap.get(item.getStudentId());
            if (enrollment == null) continue;
            validateScoreRange(item.getProcessScore(), "Điểm quá trình");
            validateScoreRange(item.getFinalScore(), "Điểm thi");
            if (item.getProcessScore() != null || item.getFinalScore() != null) {
                saveOrUpdateGrade(enrollment, processComp, item.getProcessScore());
                saveOrUpdateGrade(enrollment, finalComp, item.getFinalScore());
                updatedStudents++;
            }
        }

        return ResponseEntity.ok(Map.of(
                "message", "Đã lưu điểm cho " + updatedStudents + " sinh viên thành công!",
                "updatedCount", updatedStudents
        ));
    }

    private GradeComponent getOrCreateComponent(String name, double defaultWeight) {
        return componentRepository.findByNameIgnoreCase(name).orElseGet(() -> {
            GradeComponent gc = new GradeComponent();
            gc.setName(name);
            gc.setWeight(defaultWeight);
            return componentRepository.save(gc);
        });
    }

    private void validateScoreRange(Double val, String label) {
        if (val != null && (Double.isNaN(val) || val < 0.0 || val > 10.0)) {
            throw new BadRequestException(label + " phải nằm trong khoảng từ 0.0 đến 10.0!");
        }
    }

    private void saveOrUpdateGrade(Enrollment enrollment, GradeComponent component, Double scoreVal) {
        if (scoreVal == null) return;
        GradeScore score = gradeScoreRepository.findByEnrollmentIdAndComponentId(enrollment.getId(), component.getId())
                .orElseGet(() -> {
                    GradeScore gs = new GradeScore();
                    gs.setEnrollment(enrollment);
                    gs.setComponent(component);
                    return gs;
                });
        score.setScore(gradeService.round1(scoreVal));
        gradeScoreRepository.save(score);
    }

    private Map<String, Object> toClassSummary(Classroom c, int studentCount) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("classId", c.getId());
        map.put("classCode", c.getClassCode());
        map.put("subjectCode", c.getSubject().getSubjectCode());
        map.put("subjectName", c.getSubject().getName());
        map.put("credits", c.getSubject().getCredits());
        map.put("semester", c.getSemester());
        map.put("academicYear", c.getAcademicYear());
        map.put("dayOfWeek", c.getDayOfWeek());
        map.put("session", c.getSession());
        map.put("tiet", c.getTiet());
        map.put("time", c.getTime());
        map.put("room", c.getRoom());
        map.put("status", c.getStatus());
        map.put("isLocked", Boolean.TRUE.equals(c.getIsLocked()));
        map.put("maxCapacity", c.getMaxCapacity() != null ? c.getMaxCapacity() : 40);
        map.put("studentCount", studentCount);
        return map;
    }
}
