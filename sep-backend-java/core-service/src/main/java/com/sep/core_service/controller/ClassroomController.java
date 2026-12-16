package com.sep.core_service.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sep.core_service.entity.Classroom;
import com.sep.core_service.entity.Enrollment;
import com.sep.core_service.entity.Student;
import com.sep.core_service.entity.Subject;
import com.sep.core_service.entity.User;
import com.sep.core_service.exception.BadRequestException;
import com.sep.core_service.exception.ConflictException;
import com.sep.core_service.exception.ResourceNotFoundException;
import com.sep.core_service.repository.ClassroomRepository;
import com.sep.core_service.repository.EnrollmentRepository;
import com.sep.core_service.repository.SubjectRepository;
import com.sep.core_service.repository.UserRepository;
import com.sep.core_service.service.IdentityProfileService;

@RestController
@RequestMapping("/api/classrooms")
public class ClassroomController {

    @Autowired private ClassroomRepository classroomRepository;
    @Autowired private SubjectRepository subjectRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private IdentityProfileService identityProfileService;

    @GetMapping
    public ResponseEntity<?> getAllClassrooms() {
        List<Map<String, Object>> result = classroomRepository.findAll().stream().map(c -> {
            List<Enrollment> activeEnrollments = enrollmentRepository.findByCourseClassIdAndStatus(c.getId(), "ENROLLED");
            Map<String, Object> map = new HashMap<>();
            map.put("id", c.getId());
            map.put("classCode", c.getClassCode());
            map.put("subjectId", c.getSubject().getId());
            map.put("subject", c.getSubject().getName());
            map.put("subjectCode", c.getSubject().getSubjectCode());
            map.put("credits", c.getSubject().getCredits());
            map.put("lecturerId", c.getLecturer() != null ? c.getLecturer().getId() : null);
            map.put("lecturer", c.getLecturer() != null ? c.getLecturer().getFullName() : "Chưa phân công");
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
        }).collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }

    @PostMapping
    public ResponseEntity<?> createClassroom(@RequestBody Map<String, Object> payload) {
        String classCode = payload.get("classCode") != null ? payload.get("classCode").toString().trim() : null;
        if (classCode == null || classCode.isBlank()) {
            throw new BadRequestException("Mã lớp không được để trống!");
        }
        if (classroomRepository.existsByClassCode(classCode)) {
            throw new ConflictException("Mã lớp đã tồn tại!");
        }
        if (payload.get("subjectId") == null) {
            throw new BadRequestException("Vui lòng chọn môn học!");
        }

        UUID subjectId = UUID.fromString(payload.get("subjectId").toString());
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy môn học!"));

        Classroom classroom = new Classroom();
        classroom.setClassCode(classCode);
        classroom.setSubject(subject);

        Object lecturerObj = payload.get("lecturerId");
        if (lecturerObj != null && !lecturerObj.toString().isBlank()) {
            User lecturer = userRepository.findById(UUID.fromString(lecturerObj.toString()))
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giảng viên!"));
            classroom.setLecturer(lecturer);
        }

        classroomRepository.save(classroom);
        return ResponseEntity.ok(Map.of("message", "Tạo lớp thành công!", "id", classroom.getId()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteClassroom(@PathVariable UUID id) {
        if (!classroomRepository.existsById(id)) {
            throw new ResourceNotFoundException("Không tìm thấy lớp học!");
        }
        classroomRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Đã xóa lớp học!"));
    }

    @PostMapping("/{classId}/students/{studentId}")
    public ResponseEntity<?> addStudentToClass(@PathVariable UUID classId, @PathVariable UUID studentId) {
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
        return ResponseEntity.ok(Map.of("message", "Thêm sinh viên vào lớp thành công!"));
    }

    @DeleteMapping("/{classId}/students/{studentId}")
    public ResponseEntity<?> removeStudentFromClass(@PathVariable UUID classId, @PathVariable UUID studentId) {
        Enrollment enrollment = enrollmentRepository.findByStudentIdAndCourseClassId(studentId, classId)
                .orElseThrow(() -> new BadRequestException("Sinh viên chưa đăng ký lớp này!"));
        if (!"ENROLLED".equals(enrollment.getStatus())) {
            throw new BadRequestException("Sinh viên không còn trong lớp này!");
        }
        enrollment.setStatus("DROPPED");
        enrollmentRepository.save(enrollment);
        return ResponseEntity.ok(Map.of("message", "Đã xóa sinh viên khỏi lớp học!"));
    }
}
