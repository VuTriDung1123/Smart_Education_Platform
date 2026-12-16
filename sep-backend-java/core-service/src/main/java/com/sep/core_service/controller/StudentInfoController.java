package com.sep.core_service.controller;

import java.util.ArrayList;
import java.util.Comparator;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.sep.core_service.entity.Classroom;
import com.sep.core_service.entity.Student;
import com.sep.core_service.entity.StudentSubjectGrade;
import com.sep.core_service.entity.Subject;
import com.sep.core_service.entity.User;
import com.sep.core_service.exception.ConflictException;
import com.sep.core_service.repository.EnrollmentRepository;
import com.sep.core_service.repository.StudentRepository;
import com.sep.core_service.repository.StudentSubjectGradeRepository;
import com.sep.core_service.repository.SubjectRepository;
import com.sep.core_service.repository.UserRepository;
import com.sep.core_service.security.SecurityUtils;
import com.sep.core_service.service.FileUploadService;
import com.sep.core_service.service.GradeService;
import com.sep.core_service.service.IdentityProfileService;

@RestController
@RequestMapping("/api/students/info")
@PreAuthorize("hasRole('STUDENT')")
public class StudentInfoController {

    @Autowired private UserRepository userRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private SubjectRepository subjectRepository;
    @Autowired private StudentSubjectGradeRepository gradeRepository;
    @Autowired private IdentityProfileService identityProfileService;
    @Autowired private FileUploadService fileUploadService;
    @Autowired private GradeService gradeService;

    @GetMapping("/timetable")
    public ResponseEntity<List<Map<String, Object>>> getTimetable() {
        Student student = identityProfileService.getOrCreateStudentByUserId(SecurityUtils.currentUserId());
        List<Map<String, Object>> timetable = enrollmentRepository.findByStudent_User_IdAndStatus(student.getId(), "ENROLLED").stream()
                .map(e -> {
                    Classroom c = e.getCourseClass();
                    Map<String, Object> map = new LinkedHashMap<>();
                    map.put("classId", c.getId().toString());
                    map.put("classCode", c.getClassCode());
                    map.put("dayOfWeek", c.getDayOfWeek());
                    map.put("session", c.getSession());
                    map.put("subject", c.getSubject().getName());
                    map.put("code", c.getSubject().getSubjectCode());
                    map.put("lecturerName", c.getLecturer() != null ? c.getLecturer().getFullName() : "Chưa phân công");
                    map.put("tiet", c.getTiet() != null ? c.getTiet() : "Chưa xếp");
                    map.put("time", c.getTime() != null ? c.getTime() : "Chưa xếp");
                    map.put("room", c.getRoom() != null ? c.getRoom() : "Phòng chờ");
                    map.put("semester", c.getSemester());
                    map.put("academicYear", c.getAcademicYear());
                    return map;
                }).collect(Collectors.toList());

        return ResponseEntity.ok(timetable);
    }

    @GetMapping("/curriculum")
    public ResponseEntity<List<Map<String, Object>>> getCurriculum() {
        Student student = identityProfileService.getOrCreateStudentByUserId(SecurityUtils.currentUserId());
        List<StudentSubjectGrade> grades = gradeRepository.findByStudentId(student.getId());
        GradeService.AcademicMetrics metrics = gradeService.computeMetrics(grades);
        Map<UUID, StudentSubjectGrade> bestBySubject = metrics.getBestBySubject();

        Set<UUID> studyingIds = enrollmentRepository.findByStudent_User_IdAndStatus(student.getId(), "ENROLLED").stream()
                .map(e -> e.getCourseClass().getSubject().getId())
                .collect(Collectors.toSet());

        Map<String, List<Map<String, Object>>> groupedSubjects = new LinkedHashMap<>();
        Map<String, int[]> electiveProgress = new LinkedHashMap<>(); // [passedCredits, requiredCredits]

        List<Subject> allSubjects = subjectRepository.findAll();
        allSubjects.sort(Comparator.comparing(Subject::getSubjectCode));

        for (Subject sub : allSubjects) {
            String cat = (sub.getCategory() == null || sub.getCategory().isBlank())
                    ? "Kiến thức chuyên ngành" : sub.getCategory();

            StudentSubjectGrade best = bestBySubject.get(sub.getId());
            boolean passed = best != null && gradeService.isPassing(best.getScore10());
            String status = passed ? "PASSED" : (studyingIds.contains(sub.getId()) ? "STUDYING" : "NOT_STARTED");

            if (Boolean.TRUE.equals(sub.getIsElective()) && sub.getElectiveGroupName() != null && !sub.getElectiveGroupName().isBlank()) {
                int req = sub.getRequiredElectiveCredits() != null ? sub.getRequiredElectiveCredits() : 0;
                electiveProgress.computeIfAbsent(sub.getElectiveGroupName(), k -> new int[]{0, req});
                if (passed) {
                    electiveProgress.get(sub.getElectiveGroupName())[0] += (sub.getCredits() != null ? sub.getCredits() : 0);
                }
            }

            Map<String, Object> subMap = new LinkedHashMap<>();
            subMap.put("id", sub.getId());
            subMap.put("subjectCode", sub.getSubjectCode());
            subMap.put("name", sub.getName());
            subMap.put("credits", sub.getCredits());
            subMap.put("status", status);
            subMap.put("isElective", Boolean.TRUE.equals(sub.getIsElective()));
            subMap.put("isCalculatedInGpa", !Boolean.FALSE.equals(sub.getIsCalculatedInGpa()));
            subMap.put("electiveGroupName", sub.getElectiveGroupName());
            subMap.put("requiredElectiveCredits", sub.getRequiredElectiveCredits());
            subMap.put("previousCodes", sub.getPreviousSubjects().stream().map(Subject::getSubjectCode).sorted().collect(Collectors.toList()));
            subMap.put("prerequisiteCodes", sub.getPrerequisiteSubjects().stream().map(Subject::getSubjectCode).sorted().collect(Collectors.toList()));
            subMap.put("corequisiteCodes", sub.getCorequisiteSubjects().stream().map(Subject::getSubjectCode).sorted().collect(Collectors.toList()));
            subMap.put("score10", best != null ? best.getScore10() : null);
            subMap.put("gradeLetter", best != null ? best.getGradeLetter() : null);

            groupedSubjects.computeIfAbsent(cat, k -> new ArrayList<>()).add(subMap);
        }

        List<Map<String, Object>> curriculum = new ArrayList<>();
        for (Map.Entry<String, List<Map<String, Object>>> entry : groupedSubjects.entrySet()) {
            long passedCount = entry.getValue().stream().filter(s -> "PASSED".equals(s.get("status"))).count();
            Map<String, Object> group = new LinkedHashMap<>();
            group.put("semester", "Khối kiến thức: " + entry.getKey());
            group.put("category", entry.getKey());
            group.put("passedCount", passedCount);
            group.put("totalCount", entry.getValue().size());
            group.put("subjects", entry.getValue());
            group.put("electiveProgress", electiveProgress);
            curriculum.add(group);
        }
        return ResponseEntity.ok(curriculum);
    }

    @GetMapping("/profile")
    public ResponseEntity<Map<String, Object>> getProfile() {
        Student student = identityProfileService.getOrCreateStudentByUserId(SecurityUtils.currentUserId());
        User user = student.getUser();
        return ResponseEntity.ok(toProfileDto(user, student));
    }

    @PutMapping("/profile")
    @Transactional
    public ResponseEntity<Map<String, Object>> updateProfile(@RequestBody Map<String, String> payload) {
        Student student = identityProfileService.getOrCreateStudentByUserId(SecurityUtils.currentUserId());
        User user = student.getUser();

        if (payload.containsKey("fullName") && payload.get("fullName") != null && !payload.get("fullName").isBlank()) {
            user.setFullName(payload.get("fullName").trim());
        }
        if (payload.containsKey("studentCode") && payload.get("studentCode") != null && !payload.get("studentCode").isBlank()) {
            String newCode = payload.get("studentCode").trim();
            if (!newCode.equals(student.getStudentCode()) && studentRepository.existsByStudentCode(newCode)) {
                throw new ConflictException("Mã sinh viên '" + newCode + "' đã tồn tại!");
            }
            user.setStudentCode(newCode);
            student.setStudentCode(newCode);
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

        Map<String, Object> res = toProfileDto(user, student);
        res.put("message", "Cập nhật hồ sơ cá nhân thành công!");
        return ResponseEntity.ok(res);
    }

    @PostMapping("/avatar")
    @Transactional
    public ResponseEntity<Map<String, String>> uploadAvatar(@RequestParam("file") MultipartFile file) {
        Student student = identityProfileService.getOrCreateStudentByUserId(SecurityUtils.currentUserId());
        User user = student.getUser();
        String url = fileUploadService.uploadImage(file, "sep_avatars");
        user.setAvatarUrl(url);
        userRepository.save(user);
        return ResponseEntity.ok(Map.of(
                "avatarUrl", url,
                "message", "Đã cập nhật ảnh đại diện thành công!"
        ));
    }

    private Map<String, Object> toProfileDto(User user, Student student) {
        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("id", user.getId());
        profile.put("username", user.getUsername());
        profile.put("fullName", user.getFullName());
        profile.put("studentCode", student.getStudentCode());
        profile.put("gender", user.getGender() != null ? user.getGender() : "");
        profile.put("dateOfBirth", user.getDateOfBirth() != null ? user.getDateOfBirth() : "");
        profile.put("placeOfBirth", user.getPlaceOfBirth() != null ? user.getPlaceOfBirth() : "");
        profile.put("major", user.getMajor() != null ? user.getMajor() : "Công nghệ Thông tin");
        profile.put("batch", user.getBatch() != null ? user.getBatch() : String.valueOf(student.getEnrollmentYear()));
        profile.put("email", user.getEmail());
        profile.put("phone", user.getPhone() != null ? user.getPhone() : "");
        profile.put("avatarUrl", user.getAvatarUrl());
        profile.put("status", student.getAcademicStatus() != null ? student.getAcademicStatus() : "STUDYING");
        profile.put("hasFaceVector", user.getFaceVector() != null && !user.getFaceVector().isBlank());
        return profile;
    }
}
