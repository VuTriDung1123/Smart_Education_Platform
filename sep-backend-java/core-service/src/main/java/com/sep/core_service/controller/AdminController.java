package com.sep.core_service.controller;

import java.util.ArrayList;
import java.util.Comparator;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sep.core_service.entity.Classroom;
import com.sep.core_service.entity.Semester;
import com.sep.core_service.entity.StudentSubjectGrade;
import com.sep.core_service.entity.User;
import com.sep.core_service.exception.BadRequestException;
import com.sep.core_service.exception.ConflictException;
import com.sep.core_service.exception.ResourceNotFoundException;
import com.sep.core_service.repository.ClassroomRepository;
import com.sep.core_service.repository.DepartmentRepository;
import com.sep.core_service.repository.EnrollmentRepository;
import com.sep.core_service.repository.SemesterRepository;
import com.sep.core_service.repository.StudentSubjectGradeRepository;
import com.sep.core_service.repository.SubjectRepository;
import com.sep.core_service.repository.UserRepository;
import com.sep.core_service.service.GradeService;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    @Autowired private SemesterRepository semesterRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private SubjectRepository subjectRepository;
    @Autowired private ClassroomRepository classroomRepository;
    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private StudentSubjectGradeRepository studentSubjectGradeRepository;
    @Autowired private GradeService gradeService;

    @GetMapping("/semesters")
    public ResponseEntity<List<Semester>> getAllSemesters() {
        List<Semester> list = semesterRepository.findAll();
        list.sort(Comparator.comparing(Semester::getStartDate, Comparator.nullsLast(Comparator.reverseOrder())));
        return ResponseEntity.ok(list);
    }

    @PostMapping("/semesters")
    @Transactional
    public ResponseEntity<Semester> createSemester(@RequestBody Semester semester) {
        if (semester.getName() == null || semester.getName().isBlank()) {
            throw new BadRequestException("Tên học kỳ không được để trống!");
        }
        String name = semester.getName().trim();
        if (semesterRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Học kỳ '" + name + "' đã tồn tại!");
        }
        if (semester.getStartDate() != null && semester.getEndDate() != null
                && semester.getEndDate().isBefore(semester.getStartDate())) {
            throw new BadRequestException("Ngày kết thúc không được trước ngày bắt đầu!");
        }

        semester.setId(null);
        semester.setName(name);
        semester.setIsActive(false);
        semester.setIsRegistrationOpen(false);
        return ResponseEntity.ok(semesterRepository.save(semester));
    }

    @PutMapping("/semesters/{id}")
    @Transactional
    public ResponseEntity<Semester> updateSemester(@PathVariable UUID id, @RequestBody Semester details) {
        Semester sem = semesterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy Học kỳ!"));
        if (details.getName() == null || details.getName().isBlank()) {
            throw new BadRequestException("Tên học kỳ không được để trống!");
        }
        String newName = details.getName().trim();
        if (!newName.equalsIgnoreCase(sem.getName()) && semesterRepository.existsByNameIgnoreCase(newName)) {
            throw new ConflictException("Học kỳ '" + newName + "' đã tồn tại!");
        }
        if (details.getStartDate() != null && details.getEndDate() != null
                && details.getEndDate().isBefore(details.getStartDate())) {
            throw new BadRequestException("Ngày kết thúc không được trước ngày bắt đầu!");
        }

        sem.setName(newName);
        sem.setStartDate(details.getStartDate());
        sem.setEndDate(details.getEndDate());
        return ResponseEntity.ok(semesterRepository.save(sem));
    }

    @DeleteMapping("/semesters/{id}")
    @Transactional
    public ResponseEntity<Map<String, String>> deleteSemester(@PathVariable UUID id) {
        Semester sem = semesterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy Học kỳ!"));
        if (Boolean.TRUE.equals(sem.getIsActive())) {
            throw new BadRequestException("Không thể xóa học kỳ đang kích hoạt! Vui lòng chuyển sang học kỳ khác trước.");
        }
        if (classroomRepository.existsBySemesterEntityId(id)) {
            throw new ConflictException("Không thể xóa học kỳ vì đã có lớp học phần thuộc học kỳ này!");
        }
        semesterRepository.delete(sem);
        return ResponseEntity.ok(Map.of("message", "Đã xóa học kỳ thành công!"));
    }

    @PutMapping("/semesters/{id}/toggle")
    @Transactional
    public ResponseEntity<Semester> toggleSemesterStatus(@PathVariable UUID id, @RequestParam String type) {
        Semester sem = semesterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy Học kỳ!"));

        if ("active".equalsIgnoreCase(type)) {
            boolean currentlyActive = Boolean.TRUE.equals(sem.getIsActive());
            if (!currentlyActive) {
                semesterRepository.findAll().forEach(s -> {
                    if (Boolean.TRUE.equals(s.getIsActive())) {
                        s.setIsActive(false);
                        semesterRepository.save(s);
                    }
                });
                sem.setIsActive(true);
            } else {
                sem.setIsActive(false);
            }
        } else if ("registration".equalsIgnoreCase(type)) {
            boolean currentlyOpen = Boolean.TRUE.equals(sem.getIsRegistrationOpen());
            sem.setIsRegistrationOpen(!currentlyOpen);
        } else {
            throw new BadRequestException("Loại trạng thái không hợp lệ (chỉ chấp nhận 'active' hoặc 'registration')!");
        }

        return ResponseEntity.ok(semesterRepository.save(sem));
    }

    @GetMapping("/dashboard/analytics")
    public ResponseEntity<Map<String, Object>> getDashboardAnalytics() {
        List<User> allUsers = userRepository.findAll();
        long totalStudents = allUsers.stream().filter(u -> u.getRoles() != null && u.getRoles().stream().anyMatch(r -> "STUDENT".equals(r.getName()))).count();
        long totalLecturers = allUsers.stream().filter(u -> u.getRoles() != null && u.getRoles().stream().anyMatch(r -> "LECTURER".equals(r.getName()))).count();
        long totalAdmins = allUsers.stream().filter(u -> u.getRoles() != null && u.getRoles().stream().anyMatch(r -> "ADMIN".equals(r.getName()))).count();

        long totalSubjects = subjectRepository.count();
        long totalDepartments = departmentRepository.count();
        List<Classroom> classrooms = classroomRepository.findAll();

        int fullClasses = 0;
        int totalEnrolledSeats = 0;
        int totalCapacity = 0;
        for (Classroom c : classrooms) {
            int maxCap = c.getMaxCapacity() != null && c.getMaxCapacity() > 0 ? c.getMaxCapacity() : 40;
            long enrolled = enrollmentRepository.countByCourseClassIdAndStatus(c.getId(), "ENROLLED");
            totalCapacity += maxCap;
            totalEnrolledSeats += (int) enrolled;
            if (enrolled >= maxCap) fullClasses++;
        }

        List<StudentSubjectGrade> allGrades = studentSubjectGradeRepository.findAll();
        double sumGpa4 = 0.0;
        int gpaGradeCount = 0;
        int failedCount = 0;
        int gradedTotal = 0;

        Map<String, int[]> subjectFailStats = new HashMap<>(); // [total, failed]
        for (StudentSubjectGrade g : allGrades) {
            if (g.getScore10() == null || g.getSubject() == null) continue;
            gradedTotal++;
            boolean passed = gradeService.isPassing(g.getScore10());
            if (!passed) failedCount++;

            if (!Boolean.FALSE.equals(g.getSubject().getIsCalculatedInGpa())) {
                sumGpa4 += (g.getScore4() != null ? g.getScore4() : gradeService.convertToGrade4(g.getScore10()));
                gpaGradeCount++;
            }

            String label = g.getSubject().getSubjectCode() + " - " + g.getSubject().getName();
            subjectFailStats.computeIfAbsent(label, k -> new int[]{0, 0});
            subjectFailStats.get(label)[0]++;
            if (!passed) subjectFailStats.get(label)[1]++;
        }

        double avgGpa4 = gpaGradeCount > 0 ? gradeService.round2(sumGpa4 / gpaGradeCount) : 0.0;
        double failRate = gradedTotal > 0 ? gradeService.round1((failedCount * 100.0) / gradedTotal) : 0.0;

        List<Map<String, Object>> hardestSubjects = subjectFailStats.entrySet().stream()
                .map(e -> {
                    int total = e.getValue()[0];
                    int failed = e.getValue()[1];
                    double rate = total > 0 ? gradeService.round1((failed * 100.0) / total) : 0.0;
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("subject", e.getKey());
                    row.put("totalStudents", total);
                    row.put("failedStudents", failed);
                    row.put("failRate", rate);
                    return row;
                })
                .sorted((a, b) -> Double.compare((Double) b.get("failRate"), (Double) a.get("failRate")))
                .limit(5)
                .collect(Collectors.toList());

        Semester activeSem = semesterRepository.findByIsActiveTrue().orElse(null);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("totalStudents", totalStudents);
        response.put("totalLecturers", totalLecturers);
        response.put("totalAdmins", totalAdmins);
        response.put("totalSubjects", totalSubjects);
        response.put("totalDepartments", totalDepartments);
        response.put("totalClasses", classrooms.size());
        response.put("fullClasses", fullClasses);
        response.put("availableClasses", Math.max(0, classrooms.size() - fullClasses));
        response.put("totalEnrolledSeats", totalEnrolledSeats);
        response.put("totalCapacity", totalCapacity);
        response.put("averageGpa4", avgGpa4);
        response.put("failRate", failRate);
        response.put("hardestSubjects", hardestSubjects);
        response.put("activeSemester", activeSem != null ? activeSem.getName() : "Chưa kích hoạt");
        response.put("isRegistrationOpen", activeSem != null && Boolean.TRUE.equals(activeSem.getIsRegistrationOpen()));

        List<Map<String, Object>> roleData = new ArrayList<>();
        roleData.add(Map.of("name", "Sinh viên", "quantity", totalStudents, "fill", "#28a745"));
        roleData.add(Map.of("name", "Giảng viên", "quantity", totalLecturers, "fill", "#fd7e14"));
        roleData.add(Map.of("name", "Quản trị viên", "quantity", totalAdmins, "fill", "#007bff"));
        response.put("roleDistribution", roleData);

        return ResponseEntity.ok(response);
    }
}
