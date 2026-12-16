package com.sep.core_service.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sep.core_service.dto.admin.ClassroomRequest;
import com.sep.core_service.entity.Classroom;
import com.sep.core_service.entity.Enrollment;
import com.sep.core_service.entity.Semester;
import com.sep.core_service.entity.Student;
import com.sep.core_service.entity.Subject;
import com.sep.core_service.entity.User;
import com.sep.core_service.exception.BadRequestException;
import com.sep.core_service.exception.ConflictException;
import com.sep.core_service.exception.ResourceNotFoundException;
import com.sep.core_service.repository.AnnouncementRepository;
import com.sep.core_service.repository.AssignmentRepository;
import com.sep.core_service.repository.AttendanceSessionRepository;
import com.sep.core_service.repository.ClassroomRepository;
import com.sep.core_service.repository.EnrollmentRepository;
import com.sep.core_service.repository.SemesterRepository;
import com.sep.core_service.repository.SubjectRepository;
import com.sep.core_service.repository.SurveyRepository;
import com.sep.core_service.repository.UserRepository;
import com.sep.core_service.service.IdentityProfileService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/classrooms")
public class ClassroomController {

    private static final Map<Integer, String[]> SESSION_DEFAULTS = Map.of(
            1, new String[]{"1 - 3", "06:45 - 09:15"},
            2, new String[]{"4 - 6", "09:25 - 11:55"},
            3, new String[]{"1 - 5", "06:45 - 11:00"},
            4, new String[]{"7 - 9", "12:30 - 15:00"},
            5, new String[]{"10 - 12", "15:10 - 17:40"},
            6, new String[]{"13 - 15", "18:00 - 20:30"}
    );

    @Autowired private ClassroomRepository classroomRepository;
    @Autowired private SubjectRepository subjectRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private SemesterRepository semesterRepository;
    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private AssignmentRepository assignmentRepository;
    @Autowired private AnnouncementRepository announcementRepository;
    @Autowired private AttendanceSessionRepository attendanceSessionRepository;
    @Autowired private SurveyRepository surveyRepository;
    @Autowired private IdentityProfileService identityProfileService;

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getAllClassrooms() {
        List<Map<String, Object>> result = classroomRepository.findAll().stream()
                .map(this::toClassroomDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ResponseEntity<Map<String, Object>> createClassroom(@Valid @RequestBody ClassroomRequest req) {
        String classCode = req.getClassCode().trim();
        if (classroomRepository.existsByClassCode(classCode)) {
            throw new ConflictException("Mã lớp '" + classCode + "' đã tồn tại!");
        }

        Classroom classroom = new Classroom();
        applyClassroomFields(classroom, req);
        Classroom saved = classroomRepository.save(classroom);
        return ResponseEntity.ok(toClassroomDto(saved));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ResponseEntity<Map<String, Object>> updateClassroom(
            @PathVariable UUID id,
            @Valid @RequestBody ClassroomRequest req) {
        Classroom classroom = classroomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học!"));

        String classCode = req.getClassCode().trim();
        if (!classCode.equalsIgnoreCase(classroom.getClassCode()) && classroomRepository.existsByClassCode(classCode)) {
            throw new ConflictException("Mã lớp '" + classCode + "' đã tồn tại!");
        }

        applyClassroomFields(classroom, req);
        Classroom saved = classroomRepository.save(classroom);
        return ResponseEntity.ok(toClassroomDto(saved));
    }

    @PutMapping("/{id}/unlock")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ResponseEntity<Map<String, Object>> unlockGrades(@PathVariable UUID id) {
        Classroom classroom = classroomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học!"));
        classroom.setIsLocked(false);
        classroomRepository.save(classroom);
        return ResponseEntity.ok(Map.of("message", "Đã mở khóa bảng điểm cho lớp " + classroom.getClassCode() + "!", "isLocked", false));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ResponseEntity<Map<String, String>> deleteClassroom(@PathVariable UUID id) {
        if (!classroomRepository.existsById(id)) {
            throw new ResourceNotFoundException("Không tìm thấy lớp học!");
        }
        if (enrollmentRepository.countByCourseClassId(id) > 0
                || assignmentRepository.countByClassroomId(id) > 0
                || announcementRepository.countByClassroomId(id) > 0
                || attendanceSessionRepository.countByCourseClassId(id) > 0
                || surveyRepository.countByCourseClassId(id) > 0) {
            throw new ConflictException("Không thể xóa lớp học phần đã có sinh viên đăng ký, bài tập, điểm danh, thông báo hoặc khảo sát! Vui lòng chuyển trạng thái lớp sang CLOSED.");
        }
        classroomRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Đã xóa lớp học thành công!"));
    }

    @GetMapping("/{classId}/students")
    @PreAuthorize("hasAnyRole('ADMIN', 'LECTURER')")
    public ResponseEntity<List<Map<String, Object>>> getEnrolledStudents(@PathVariable UUID classId) {
        if (!classroomRepository.existsById(classId)) {
            throw new ResourceNotFoundException("Không tìm thấy lớp học!");
        }
        List<Map<String, Object>> students = enrollmentRepository.findByCourseClassIdAndStatus(classId, "ENROLLED").stream()
                .map(e -> {
                    User u = e.getStudent().getUser();
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("enrollmentId", e.getId());
                    m.put("studentId", u.getId());
                    m.put("studentCode", e.getStudent().getStudentCode());
                    m.put("fullName", u.getFullName());
                    m.put("email", u.getEmail());
                    m.put("enrolledAt", e.getEnrolledAt());
                    return m;
                }).collect(Collectors.toList());
        return ResponseEntity.ok(students);
    }

    @PostMapping("/{classId}/students/{studentId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ResponseEntity<Map<String, String>> addStudentToClass(
            @PathVariable UUID classId,
            @PathVariable UUID studentId) {
        Classroom classroom = classroomRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Lớp không tồn tại!"));
        Student student = identityProfileService.getOrCreateStudentByUserId(studentId);

        int capacity = classroom.getMaxCapacity() != null ? classroom.getMaxCapacity() : 40;
        long currentCount = enrollmentRepository.countByCourseClassIdAndStatus(classId, "ENROLLED");

        Enrollment enrollment = enrollmentRepository.findByStudentIdAndCourseClassId(student.getId(), classId).orElse(null);
        if (enrollment != null && "ENROLLED".equals(enrollment.getStatus())) {
            throw new ConflictException("Sinh viên đã đăng ký lớp này rồi!");
        }
        if (currentCount >= capacity) {
            throw new BadRequestException("Lớp học đã đạt sĩ số tối đa (" + capacity + "/" + capacity + ")!");
        }

        if (enrollment == null) {
            enrollment = new Enrollment();
            enrollment.setStudent(student);
            enrollment.setCourseClass(classroom);
        }
        enrollment.setStatus("ENROLLED");
        enrollmentRepository.save(enrollment);
        return ResponseEntity.ok(Map.of("message", "Đã thêm sinh viên vào lớp thành công!"));
    }

    @DeleteMapping("/{classId}/students/{studentId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ResponseEntity<Map<String, String>> removeStudentFromClass(
            @PathVariable UUID classId,
            @PathVariable UUID studentId) {
        Enrollment enrollment = enrollmentRepository.findByStudentIdAndCourseClassId(studentId, classId)
                .orElseThrow(() -> new ResourceNotFoundException("Sinh viên chưa đăng ký lớp này!"));
        if (!"ENROLLED".equals(enrollment.getStatus())) {
            throw new BadRequestException("Sinh viên hiện không còn trong lớp học này!");
        }
        enrollment.setStatus("DROPPED");
        enrollmentRepository.save(enrollment);
        return ResponseEntity.ok(Map.of("message", "Đã xóa sinh viên khỏi lớp học!"));
    }

    private void applyClassroomFields(Classroom classroom, ClassroomRequest req) {
        Subject subject = subjectRepository.findById(req.getSubjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy môn học!"));

        classroom.setClassCode(req.getClassCode().trim());
        classroom.setSubject(subject);

        if (req.getLecturerId() != null) {
            User lecturer = userRepository.findById(req.getLecturerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giảng viên!"));
            boolean isLecturer = lecturer.getRoles() != null
                    && lecturer.getRoles().stream().anyMatch(r -> "LECTURER".equalsIgnoreCase(r.getName()));
            if (!isLecturer) {
                throw new BadRequestException("Người được phân công dạy lớp phải có vai trò LECTURER!");
            }
            classroom.setLecturer(lecturer);
            identityProfileService.getOrCreateLecturer(lecturer, null, null, null);
        } else {
            classroom.setLecturer(null);
        }

        Semester linkedSem = null;
        if (req.getSemesterId() != null) {
            linkedSem = semesterRepository.findById(req.getSemesterId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy học kỳ!"));
        } else if (classroom.getSemesterEntity() == null) {
            linkedSem = semesterRepository.findByIsActiveTrue().orElse(null);
        } else {
            linkedSem = classroom.getSemesterEntity();
        }
        classroom.setSemesterEntity(linkedSem);

        if (req.getSemester() != null && !req.getSemester().isBlank()) {
            classroom.setSemester(req.getSemester().trim());
        } else if (linkedSem != null && linkedSem.getName() != null) {
            String[] tokens = linkedSem.getName().trim().split("\\s+");
            classroom.setSemester(tokens[0]);
            if (tokens.length > 1 && (req.getAcademicYear() == null || req.getAcademicYear().isBlank())) {
                classroom.setAcademicYear(tokens[1]);
            }
        }
        if (req.getAcademicYear() != null && !req.getAcademicYear().isBlank()) {
            classroom.setAcademicYear(req.getAcademicYear().trim());
        }

        classroom.setStatus(req.getStatus() != null && !req.getStatus().isBlank() ? req.getStatus().trim().toUpperCase() : "OPEN");
        classroom.setMaxCapacity(req.getMaxCapacity() != null ? req.getMaxCapacity() : (classroom.getMaxCapacity() != null ? classroom.getMaxCapacity() : 40));
        classroom.setDayOfWeek(req.getDayOfWeek());
        classroom.setSession(req.getSession());
        classroom.setRoom(req.getRoom() != null && !req.getRoom().isBlank() ? req.getRoom().trim() : null);

        if (req.getTiet() != null && !req.getTiet().isBlank()) {
            classroom.setTiet(req.getTiet().trim());
        } else if (req.getSession() != null && SESSION_DEFAULTS.containsKey(req.getSession())) {
            classroom.setTiet(SESSION_DEFAULTS.get(req.getSession())[0]);
        }

        if (req.getTime() != null && !req.getTime().isBlank()) {
            classroom.setTime(req.getTime().trim());
        } else if (req.getSession() != null && SESSION_DEFAULTS.containsKey(req.getSession())) {
            classroom.setTime(SESSION_DEFAULTS.get(req.getSession())[1]);
        }
    }

    private Map<String, Object> toClassroomDto(Classroom c) {
        List<Enrollment> activeEnrollments = enrollmentRepository.findByCourseClassIdAndStatus(c.getId(), "ENROLLED");
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", c.getId());
        map.put("classCode", c.getClassCode());
        map.put("subjectId", c.getSubject().getId());
        map.put("subject", c.getSubject().getName());
        map.put("subjectCode", c.getSubject().getSubjectCode());
        map.put("credits", c.getSubject().getCredits());
        map.put("lecturerId", c.getLecturer() != null ? c.getLecturer().getId() : null);
        map.put("lecturer", c.getLecturer() != null ? c.getLecturer().getFullName() : "Chưa phân công");
        map.put("semesterId", c.getSemesterEntity() != null ? c.getSemesterEntity().getId() : null);
        map.put("semester", c.getSemester());
        map.put("academicYear", c.getAcademicYear());
        map.put("status", c.getStatus());
        map.put("isLocked", Boolean.TRUE.equals(c.getIsLocked()));
        map.put("maxCapacity", c.getMaxCapacity() != null ? c.getMaxCapacity() : 40);
        map.put("dayOfWeek", c.getDayOfWeek());
        map.put("session", c.getSession());
        map.put("tiet", c.getTiet());
        map.put("time", c.getTime());
        map.put("room", c.getRoom());
        map.put("studentCount", activeEnrollments.size());
        map.put("enrolledStudentIds", activeEnrollments.stream()
                .map(e -> e.getStudent().getId().toString())
                .collect(Collectors.toList()));
        return map;
    }
}
