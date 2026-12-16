package com.sep.core_service.controller;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sep.core_service.entity.AiRecommendationLog;
import com.sep.core_service.entity.Classroom;
import com.sep.core_service.entity.Enrollment;
import com.sep.core_service.entity.Semester;
import com.sep.core_service.entity.Student;
import com.sep.core_service.entity.Subject;
import com.sep.core_service.exception.BadRequestException;
import com.sep.core_service.exception.ConflictException;
import com.sep.core_service.exception.ResourceNotFoundException;
import com.sep.core_service.repository.AiRecommendationLogRepository;
import com.sep.core_service.repository.ClassroomRepository;
import com.sep.core_service.repository.EnrollmentRepository;
import com.sep.core_service.repository.SemesterRepository;
import com.sep.core_service.repository.StudentSubjectGradeRepository;
import com.sep.core_service.repository.SubjectRepository;
import com.sep.core_service.security.SecurityUtils;
import com.sep.core_service.service.GradeService;
import com.sep.core_service.service.IdentityProfileService;
import com.sep.core_service.service.SystemConfigService;

@RestController
@RequestMapping("/api/students/registration")
@PreAuthorize("hasRole('STUDENT')")
public class StudentRegistrationController {

    @Autowired private ClassroomRepository classroomRepository;
    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private SubjectRepository subjectRepository;
    @Autowired private StudentSubjectGradeRepository gradeRepository;
    @Autowired private SemesterRepository semesterRepository;
    @Autowired private AiRecommendationLogRepository aiLogRepository;
    @Autowired private IdentityProfileService identityProfileService;
    @Autowired private SystemConfigService systemConfigService;
    @Autowired private GradeService gradeService;
    @Autowired private ObjectMapper objectMapper;

    @GetMapping("/available-classes")
    public ResponseEntity<Map<String, Object>> getAvailableClasses() {
        Student student = identityProfileService.getOrCreateStudentByUserId(SecurityUtils.currentUserId());
        Semester activeSem = semesterRepository.findByIsActiveTrue().orElse(null);
        boolean regOpen = activeSem != null && Boolean.TRUE.equals(activeSem.getIsRegistrationOpen());

        Set<UUID> myEnrolledClassIds = enrollmentRepository.findByStudent_User_IdAndStatus(student.getId(), "ENROLLED").stream()
                .map(e -> e.getCourseClass().getId())
                .collect(Collectors.toSet());

        List<Classroom> openClasses = classroomRepository.findByStatus("OPEN");
        List<Map<String, Object>> classDtos = openClasses.stream().map(c -> {
            Subject sub = c.getSubject();
            int maxCap = c.getMaxCapacity() != null ? c.getMaxCapacity() : 40;
            int enrolledCount = (int) enrollmentRepository.countByCourseClassIdAndStatus(c.getId(), "ENROLLED");
            int remaining = Math.max(0, maxCap - enrolledCount);

            Set<String> requiredCodes = new HashSet<>();
            if (sub.getPrerequisiteSubjects() != null) {
                sub.getPrerequisiteSubjects().forEach(p -> requiredCodes.add(p.getSubjectCode() + " (b)"));
            }
            if (sub.getPreviousSubjects() != null) {
                sub.getPreviousSubjects().forEach(p -> requiredCodes.add(p.getSubjectCode() + " (a)"));
            }
            String prereqText = requiredCodes.isEmpty() ? "Không"
                    : requiredCodes.stream().sorted().collect(Collectors.joining(", "));

            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", c.getId().toString());
            map.put("classCode", c.getClassCode());
            map.put("subjectId", sub.getId().toString());
            map.put("code", sub.getSubjectCode());
            map.put("name", sub.getName());
            map.put("credits", sub.getCredits());
            map.put("lecturerName", c.getLecturer() != null ? c.getLecturer().getFullName() : "Chưa phân công");
            map.put("room", c.getRoom() != null ? c.getRoom() : "Chưa xếp phòng");
            map.put("semester", c.getSemester());
            map.put("academicYear", c.getAcademicYear());
            map.put("dayOfWeek", c.getDayOfWeek());
            map.put("session", c.getSession());
            map.put("tiet", c.getTiet());
            map.put("time", c.getTime());
            map.put("schedule", formatSchedule(c));
            map.put("prerequisite", prereqText);
            map.put("enrolledCount", enrolledCount);
            map.put("maxCapacity", maxCap);
            map.put("remaining", remaining);
            map.put("status", remaining > 0 ? "OPEN" : "FULL");
            map.put("isEnrolledByMe", myEnrolledClassIds.contains(c.getId()));
            map.put("isLocked", Boolean.TRUE.equals(c.getIsLocked()));
            return map;
        }).collect(Collectors.toList());

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("isRegistrationOpen", regOpen);
        response.put("activeSemester", activeSem != null ? activeSem.getName() : "Chưa kích hoạt");
        response.put("classes", classDtos);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/enroll/{classId}")
    @Transactional
    public ResponseEntity<Map<String, Object>> enrollClass(@PathVariable UUID classId) {
        Semester activeSem = semesterRepository.findByIsActiveTrue().orElse(null);
        if (activeSem == null || !Boolean.TRUE.equals(activeSem.getIsRegistrationOpen())) {
            throw new BadRequestException("Cổng đăng ký học phần hiện đang đóng!");
        }

        Student student = identityProfileService.getOrCreateStudentByUserId(SecurityUtils.currentUserId());
        Classroom classroom = classroomRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Lớp học phần không tồn tại!"));

        if (!"OPEN".equalsIgnoreCase(classroom.getStatus())) {
            throw new BadRequestException("Lớp học phần này hiện không mở đăng ký!");
        }
        if (Boolean.TRUE.equals(classroom.getIsLocked())) {
            throw new BadRequestException("Lớp học phần này đã khóa bảng điểm!");
        }

        List<Enrollment> currentActive = enrollmentRepository.findByStudent_User_IdAndStatus(student.getId(), "ENROLLED");
        if (currentActive.stream().anyMatch(e -> e.getCourseClass().getId().equals(classId))) {
            throw new ConflictException("Bạn đã đăng ký lớp học phần này rồi!");
        }
        if (currentActive.stream().anyMatch(e -> e.getCourseClass().getSubject().getId().equals(classroom.getSubject().getId()))) {
            throw new ConflictException("Bạn đã đăng ký một lớp khác của học phần '" + classroom.getSubject().getName() + "'!");
        }

        int maxCap = classroom.getMaxCapacity() != null ? classroom.getMaxCapacity() : 40;
        long currentCount = enrollmentRepository.countByCourseClassIdAndStatus(classId, "ENROLLED");
        if (currentCount >= maxCap) {
            throw new BadRequestException("Lớp học phần đã đầy sĩ số (" + maxCap + "/" + maxCap + ")!");
        }

        // Check passed subjects for prerequisite & previous constraints
        Set<UUID> passedIds = gradeRepository.findByStudentId(student.getId()).stream()
                .filter(g -> gradeService.isPassing(g.getScore10()))
                .map(g -> g.getSubject().getId())
                .collect(Collectors.toSet());

        Set<UUID> studyingSubjectIds = currentActive.stream()
                .map(e -> e.getCourseClass().getSubject().getId())
                .collect(Collectors.toSet());

        Subject subject = classroom.getSubject();
        List<String> missingReqs = new ArrayList<>();
        if (subject.getPrerequisiteSubjects() != null) {
            for (Subject prereq : subject.getPrerequisiteSubjects()) {
                if (!passedIds.contains(prereq.getId())) {
                    missingReqs.add(prereq.getName() + " [" + prereq.getSubjectCode() + "] (tiên quyết)");
                }
            }
        }
        if (subject.getPreviousSubjects() != null) {
            for (Subject prev : subject.getPreviousSubjects()) {
                if (!passedIds.contains(prev.getId())) {
                    missingReqs.add(prev.getName() + " [" + prev.getSubjectCode() + "] (học trước)");
                }
            }
        }
        if (!missingReqs.isEmpty()) {
            throw new BadRequestException("Chưa đạt điều kiện môn học: " + String.join(", ", missingReqs));
        }

        if (subject.getCorequisiteSubjects() != null) {
            List<String> missingCoreqs = new ArrayList<>();
            for (Subject coreq : subject.getCorequisiteSubjects()) {
                if (!passedIds.contains(coreq.getId()) && !studyingSubjectIds.contains(coreq.getId())) {
                    missingCoreqs.add(coreq.getName() + " [" + coreq.getSubjectCode() + "]");
                }
            }
            if (!missingCoreqs.isEmpty()) {
                throw new BadRequestException("Cần học song hành (hoặc đã đạt) môn: " + String.join(", ", missingCoreqs));
            }
        }

        // Check schedule conflict
        if (classroom.getDayOfWeek() != null && classroom.getSession() != null) {
            for (Enrollment existing : currentActive) {
                Classroom other = existing.getCourseClass();
                if (classroom.getDayOfWeek().equals(other.getDayOfWeek())
                        && classroom.getSession().equals(other.getSession())) {
                    throw new ConflictException("Trùng lịch học với lớp " + other.getClassCode()
                            + " (" + other.getSubject().getName() + " - " + formatSchedule(other) + ")!");
                }
            }
        }

        // Reactivate DROPPED enrollment if exists, else create new
        Enrollment enrollment = enrollmentRepository.findByStudentIdAndCourseClassId(student.getId(), classId)
                .orElseGet(() -> {
                    Enrollment e = new Enrollment();
                    e.setStudent(student);
                    e.setCourseClass(classroom);
                    return e;
                });
        enrollment.setStatus("ENROLLED");
        enrollmentRepository.save(enrollment);

        // Track AI recommendation acceptance
        markAiRecommendationAccepted(student.getId(), subject.getSubjectCode());

        return ResponseEntity.ok(Map.of(
                "message", "Đăng ký lớp " + classroom.getClassCode() + " (" + subject.getName() + ") thành công!",
                "classId", classId.toString()
        ));
    }

    @DeleteMapping("/drop/{classId}")
    @Transactional
    public ResponseEntity<Map<String, String>> dropClass(@PathVariable UUID classId) {
        Semester activeSem = semesterRepository.findByIsActiveTrue().orElse(null);
        if (activeSem == null || !Boolean.TRUE.equals(activeSem.getIsRegistrationOpen())) {
            throw new BadRequestException("Cổng đăng ký học phần đã đóng, không thể hủy học phần!");
        }

        Student student = identityProfileService.getOrCreateStudentByUserId(SecurityUtils.currentUserId());
        Enrollment enrollment = enrollmentRepository.findByStudentIdAndCourseClassId(student.getId(), classId)
                .filter(e -> "ENROLLED".equals(e.getStatus()))
                .orElseThrow(() -> new ResourceNotFoundException("Bạn chưa đăng ký lớp học phần này!"));

        if (Boolean.TRUE.equals(enrollment.getCourseClass().getIsLocked())) {
            throw new BadRequestException("Lớp học phần đã khóa bảng điểm, không thể hủy đăng ký!");
        }

        enrollment.setStatus("DROPPED");
        enrollmentRepository.save(enrollment);

        return ResponseEntity.ok(Map.of("message", "Đã hủy đăng ký lớp " + enrollment.getCourseClass().getClassCode() + " thành công!"));
    }

    @GetMapping("/ai-recommendations")
    @Transactional
    public ResponseEntity<Map<String, Object>> getAiRecommendations() {
        boolean aiEnabled = systemConfigService.getBoolean(SystemConfigService.KEY_AI_SUGGESTION, true);
        if (!aiEnabled) {
            return ResponseEntity.ok(Map.of(
                    "enabled", false,
                    "message", "Tính năng AI Advisor hiện đang tạm tắt bởi Quản trị viên.",
                    "recommendations", List.of()
            ));
        }

        Student student = identityProfileService.getOrCreateStudentByUserId(SecurityUtils.currentUserId());

        Set<UUID> passedIds = gradeRepository.findByStudentId(student.getId()).stream()
                .filter(g -> gradeService.isPassing(g.getScore10()))
                .map(g -> g.getSubject().getId())
                .collect(Collectors.toSet());

        Set<UUID> studyingIds = enrollmentRepository.findByStudent_User_IdAndStatus(student.getId(), "ENROLLED").stream()
                .map(e -> e.getCourseClass().getSubject().getId())
                .collect(Collectors.toSet());

        // Map open classes by subjectId to prioritize subjects currently available for enrollment
        Map<UUID, Classroom> openClassBySubject = new HashMap<>();
        for (Classroom c : classroomRepository.findByStatus("OPEN")) {
            int maxCap = c.getMaxCapacity() != null ? c.getMaxCapacity() : 40;
            long enrolled = enrollmentRepository.countByCourseClassIdAndStatus(c.getId(), "ENROLLED");
            if (enrolled < maxCap) {
                openClassBySubject.putIfAbsent(c.getSubject().getId(), c);
            }
        }

        List<Map<String, Object>> candidates = new ArrayList<>();
        for (Subject sub : subjectRepository.findAll()) {
            if (passedIds.contains(sub.getId()) || studyingIds.contains(sub.getId())) continue;

            Set<Subject> allRequirements = new HashSet<>();
            if (sub.getPrerequisiteSubjects() != null) allRequirements.addAll(sub.getPrerequisiteSubjects());
            if (sub.getPreviousSubjects() != null) allRequirements.addAll(sub.getPreviousSubjects());

            boolean eligible = true;
            for (Subject req : allRequirements) {
                if (!passedIds.contains(req.getId())) {
                    eligible = false;
                    break;
                }
            }
            if (!eligible) continue;

            boolean isElective = Boolean.TRUE.equals(sub.getIsElective());
            int match = isElective ? 75 : 95;
            String reason = isElective
                    ? "Môn tự chọn phù hợp chuyên ngành và đã đủ điều kiện học."
                    : "Học phần bắt buộc tiếp theo trong lộ trình chuẩn.";

            if (!allRequirements.isEmpty()) {
                match = Math.min(99, match + 4);
                reason = "Bạn vừa hoàn thành học phần tiền đề ("
                        + allRequirements.stream().map(Subject::getSubjectCode).limit(2).collect(Collectors.joining(", "))
                        + "), nên học ngay để nối mạch kiến thức.";
            }

            Classroom openClass = openClassBySubject.get(sub.getId());

            Map<String, Object> rec = new LinkedHashMap<>();
            rec.put("subjectId", sub.getId().toString());
            rec.put("code", sub.getSubjectCode());
            rec.put("name", sub.getName());
            rec.put("credits", sub.getCredits());
            rec.put("match", match);
            rec.put("type", isElective ? "TỰ CHỌN" : "BẮT BUỘC");
            rec.put("reason", reason);
            rec.put("hasOpenClass", openClass != null);
            rec.put("openClassId", openClass != null ? openClass.getId().toString() : null);
            rec.put("openClassCode", openClass != null ? openClass.getClassCode() : null);
            candidates.add(rec);
        }

        // Rank ALL candidates first, then pick Top 4 (fixes premature break bug!)
        candidates.sort(Comparator
                .comparing((Map<String, Object> m) -> (Boolean) m.get("hasOpenClass")).reversed()
                .thenComparing(Comparator.comparingInt((Map<String, Object> m) -> (Integer) m.get("match")).reversed())
                .thenComparing(m -> String.valueOf(m.get("code"))));

        List<Map<String, Object>> top4 = candidates.stream().limit(4).collect(Collectors.toList());

        // Persist audit log to ai_recommendation_logs (deduplicated within 5 min window)
        if (!top4.isEmpty()) {
            logAiRecommendation(student, top4);
        }

        return ResponseEntity.ok(Map.of(
                "enabled", true,
                "recommendations", top4
        ));
    }

    private void logAiRecommendation(Student student, List<Map<String, Object>> top4) {
        try {
            List<String> summaryCodes = top4.stream()
                    .map(m -> m.get("code") + " - " + m.get("name"))
                    .collect(Collectors.toList());
            String contentJson = objectMapper.writeValueAsString(summaryCodes);

            List<AiRecommendationLog> recent = aiLogRepository.findByStudentIdOrderByGeneratedAtDesc(student.getId());
            if (!recent.isEmpty()) {
                AiRecommendationLog latest = recent.get(0);
                if (latest.getGeneratedAt() != null
                        && latest.getGeneratedAt().isAfter(LocalDateTime.now().minusMinutes(5))
                        && contentJson.equals(latest.getSuggestedContent())) {
                    return;
                }
            }

            AiRecommendationLog log = new AiRecommendationLog();
            log.setStudent(student);
            log.setRecommendationType("SUBJECT_SUGGESTION");
            log.setSuggestedContent(contentJson);
            log.setIsAcceptedByStudent(false);
            aiLogRepository.save(log);
        } catch (Exception ignored) {}
    }

    private void markAiRecommendationAccepted(UUID studentId, String subjectCode) {
        List<AiRecommendationLog> recent = aiLogRepository.findByStudentIdOrderByGeneratedAtDesc(studentId);
        for (AiRecommendationLog log : recent.stream().limit(3).collect(Collectors.toList())) {
            if (!Boolean.TRUE.equals(log.getIsAcceptedByStudent())
                    && log.getSuggestedContent() != null
                    && log.getSuggestedContent().contains(subjectCode)) {
                log.setIsAcceptedByStudent(true);
                aiLogRepository.save(log);
                break;
            }
        }
    }

    private String formatSchedule(Classroom c) {
        if (c.getDayOfWeek() == null) {
            return "Chưa xếp lịch";
        }
        String dayLabel = c.getDayOfWeek() == 8 ? "Chủ nhật" : "Thứ " + c.getDayOfWeek();
        String tietLabel = (c.getTiet() != null && !c.getTiet().isBlank()) ? "Tiết " + c.getTiet() : "Chưa xếp tiết";
        String roomLabel = (c.getRoom() != null && !c.getRoom().isBlank()) ? " • " + c.getRoom() : "";
        return dayLabel + " (" + tietLabel + ")" + roomLabel;
    }
}
