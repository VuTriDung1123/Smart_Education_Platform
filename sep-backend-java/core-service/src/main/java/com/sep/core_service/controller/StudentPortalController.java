package com.sep.core_service.controller;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sep.core_service.entity.Classroom;
import com.sep.core_service.entity.Enrollment;
import com.sep.core_service.entity.GradeComponent;
import com.sep.core_service.entity.GradeScore;
import com.sep.core_service.entity.Student;
import com.sep.core_service.entity.Subject;
import com.sep.core_service.entity.User;
import com.sep.core_service.exception.ConflictException;
import com.sep.core_service.exception.ForbiddenException;
import com.sep.core_service.repository.EnrollmentRepository;
import com.sep.core_service.repository.GradeScoreRepository;
import com.sep.core_service.repository.StudentRepository;
import com.sep.core_service.repository.UserRepository;
import com.sep.core_service.security.SecurityUtils;
import com.sep.core_service.service.GradeService;
import com.sep.core_service.service.IdentityProfileService;

@RestController
@RequestMapping("/api/student-portal")
@PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
public class StudentPortalController {

    @Autowired private UserRepository userRepository;
    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private GradeScoreRepository gradeScoreRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private IdentityProfileService identityProfileService;
    @Autowired private GradeService gradeService;

    @GetMapping("/me/{userId}")
    public ResponseEntity<Map<String, Object>> getMyPortalData(@PathVariable UUID userId) {
        verifySelfOrAdmin(userId);
        Student student = identityProfileService.getOrCreateStudentByUserId(userId);
        User user = student.getUser();

        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("fullName", user.getFullName());
        profile.put("studentCode", student.getStudentCode());
        profile.put("gender", user.getGender() != null ? user.getGender() : "");
        profile.put("dateOfBirth", user.getDateOfBirth() != null ? user.getDateOfBirth() : "");
        profile.put("placeOfBirth", user.getPlaceOfBirth() != null ? user.getPlaceOfBirth() : "");
        profile.put("major", user.getMajor() != null ? user.getMajor() : "Công nghệ thông tin");
        profile.put("batch", user.getBatch() != null ? user.getBatch() : String.valueOf(student.getEnrollmentYear()));
        profile.put("email", user.getEmail());
        profile.put("phone", user.getPhone() != null ? user.getPhone() : "");

        List<Enrollment> enrollments = enrollmentRepository.findByStudent_User_IdAndStatus(userId, "ENROLLED");
        List<Map<String, Object>> gradesData = new ArrayList<>();

        for (Enrollment enrollment : enrollments) {
            Classroom courseClass = enrollment.getCourseClass();
            Subject subject = courseClass.getSubject();

            Map<String, Object> gradeEntry = new LinkedHashMap<>();
            gradeEntry.put("subjectCode", subject.getSubjectCode());
            gradeEntry.put("subjectName", subject.getName());
            gradeEntry.put("credits", subject.getCredits());
            gradeEntry.put("semester", courseClass.getSemester() + " " + courseClass.getAcademicYear());

            List<GradeScore> scores = gradeScoreRepository.findByEnrollmentId(enrollment.getId());
            Double processScore = null;
            Double finalExamScore = null;

            for (GradeScore gs : scores) {
                GradeComponent component = gs.getComponent();
                if (component == null || component.getName() == null) continue;
                String name = component.getName().toUpperCase();
                if (name.contains("QUÁ TRÌNH") || name.contains("CHUYÊN CẦN")) {
                    processScore = gs.getScore();
                } else if (name.contains("THI") || name.contains("CUỐI KỲ")) {
                    finalExamScore = gs.getScore();
                }
            }

            Double totalScore = null;
            String letterGrade = null;
            String status = "Chưa có điểm";
            if (processScore != null && finalExamScore != null) {
                totalScore = gradeService.calculateFinalScore(scores);
                letterGrade = gradeService.convertToGradeLetter(totalScore);
                status = gradeService.isPassing(totalScore) ? "Đạt" : "Học lại";
            }

            gradeEntry.put("processScore", processScore);
            gradeEntry.put("finalScore", finalExamScore);
            gradeEntry.put("totalScore", totalScore);
            gradeEntry.put("letterGrade", letterGrade);
            gradeEntry.put("status", status);
            gradesData.add(gradeEntry);
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("profile", profile);
        response.put("grades", gradesData);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/profile/{userId}")
    @Transactional
    public ResponseEntity<Map<String, String>> updateStudentProfile(
            @PathVariable UUID userId,
            @RequestBody Map<String, String> payload) {
        verifySelfOrAdmin(userId);
        Student student = identityProfileService.getOrCreateStudentByUserId(userId);
        User user = student.getUser();

        String newStudentCode = payload.get("studentCode");
        if (newStudentCode != null && !newStudentCode.isBlank()) {
            String trimmed = newStudentCode.trim();
            if (!trimmed.equals(student.getStudentCode()) && studentRepository.existsByStudentCode(trimmed)) {
                throw new ConflictException("Mã sinh viên '" + trimmed + "' đã tồn tại!");
            }
            user.setStudentCode(trimmed);
            student.setStudentCode(trimmed);
        }

        if (payload.containsKey("fullName") && payload.get("fullName") != null && !payload.get("fullName").isBlank()) {
            user.setFullName(payload.get("fullName").trim());
        }
        if (payload.containsKey("gender")) user.setGender(payload.get("gender"));
        if (payload.containsKey("dateOfBirth")) user.setDateOfBirth(payload.get("dateOfBirth"));
        if (payload.containsKey("placeOfBirth")) user.setPlaceOfBirth(payload.get("placeOfBirth"));
        if (payload.containsKey("major")) user.setMajor(payload.get("major"));
        if (payload.containsKey("phone")) user.setPhone(payload.get("phone"));
        if (payload.containsKey("batch")) {
            user.setBatch(payload.get("batch"));
            student.setEnrollmentYear(identityProfileService.parseEnrollmentYear(payload.get("batch")));
        }

        userRepository.save(user);
        studentRepository.save(student);
        return ResponseEntity.ok(Map.of("message", "Cập nhật hồ sơ thành công!"));
    }

    private void verifySelfOrAdmin(UUID targetUserId) {
        if (!SecurityUtils.isAdmin() && !SecurityUtils.currentUserId().equals(targetUserId)) {
            throw new ForbiddenException("Bạn không có quyền truy cập hoặc chỉnh sửa hồ sơ của sinh viên khác!");
        }
    }
}
