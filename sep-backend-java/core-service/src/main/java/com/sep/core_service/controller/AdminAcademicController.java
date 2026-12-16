package com.sep.core_service.controller;

import java.time.LocalDateTime;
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

import com.sep.core_service.entity.Department;
import com.sep.core_service.entity.Lecturer;
import com.sep.core_service.entity.ThesisRegistration;
import com.sep.core_service.entity.ThesisSubmission;
import com.sep.core_service.entity.ThesisTopic;
import com.sep.core_service.entity.User;
import com.sep.core_service.exception.BadRequestException;
import com.sep.core_service.exception.ConflictException;
import com.sep.core_service.exception.ResourceNotFoundException;
import com.sep.core_service.repository.DepartmentRepository;
import com.sep.core_service.repository.LecturerRepository;
import com.sep.core_service.repository.ThesisRegistrationRepository;
import com.sep.core_service.repository.ThesisSubmissionRepository;
import com.sep.core_service.repository.ThesisTopicRepository;
import com.sep.core_service.repository.UserRepository;
import com.sep.core_service.service.IdentityProfileService;

@RestController
@RequestMapping("/api/admin/academic")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAcademicController {

    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private LecturerRepository lecturerRepository;
    @Autowired private ThesisTopicRepository thesisTopicRepository;
    @Autowired private ThesisRegistrationRepository thesisRegistrationRepository;
    @Autowired private ThesisSubmissionRepository thesisSubmissionRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private IdentityProfileService identityProfileService;

    // ==========================================
    // MODULE 1: QUẢN LÝ KHOA (DEPARTMENTS)
    // ==========================================
    @GetMapping("/departments")
    public ResponseEntity<List<Map<String, Object>>> getAllDepartments() {
        List<Map<String, Object>> result = departmentRepository.findAll().stream().map(dept -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", dept.getId());
            map.put("name", dept.getName());
            map.put("createdAt", dept.getCreatedAt());
            map.put("lecturerCount", lecturerRepository.countByDepartmentId(dept.getId()));
            return map;
        }).collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    @PostMapping("/departments")
    public ResponseEntity<Department> createDepartment(@RequestBody Map<String, String> payload) {
        String rawName = payload.get("name");
        if (rawName == null || rawName.isBlank()) {
            throw new BadRequestException("Tên khoa không được để trống!");
        }
        String name = rawName.trim();
        if (departmentRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Tên khoa '" + name + "' đã tồn tại!");
        }
        Department dept = new Department();
        dept.setName(name);
        dept.setCreatedAt(LocalDateTime.now());
        return ResponseEntity.ok(departmentRepository.save(dept));
    }

    @PutMapping("/departments/{id}")
    public ResponseEntity<Department> updateDepartment(@PathVariable UUID id, @RequestBody Map<String, String> payload) {
        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy Khoa!"));
        String rawName = payload.get("name");
        if (rawName == null || rawName.isBlank()) {
            throw new BadRequestException("Tên khoa không được để trống!");
        }
        String name = rawName.trim();
        if (!name.equalsIgnoreCase(dept.getName()) && departmentRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Tên khoa '" + name + "' đã tồn tại!");
        }
        dept.setName(name);
        return ResponseEntity.ok(departmentRepository.save(dept));
    }

    @DeleteMapping("/departments/{id}")
    public ResponseEntity<Map<String, String>> deleteDepartment(@PathVariable UUID id) {
        if (!departmentRepository.existsById(id)) {
            throw new ResourceNotFoundException("Không tìm thấy Khoa!");
        }
        long lecturerCount = lecturerRepository.countByDepartmentId(id);
        if (lecturerCount > 0) {
            throw new ConflictException("Không thể xóa Khoa vì còn " + lecturerCount + " giảng viên thuộc Khoa này!");
        }
        departmentRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Xóa khoa thành công!"));
    }

    // ==========================================
    // MODULE 2: QUẢN LÝ ĐỒ ÁN / KHÓA LUẬN (THESIS)
    // ==========================================
    @GetMapping("/theses")
    public ResponseEntity<List<Map<String, Object>>> getAllTheses() {
        List<ThesisTopic> topics = thesisTopicRepository.findAll();
        List<UUID> topicIds = topics.stream().map(ThesisTopic::getId).collect(Collectors.toList());

        Map<UUID, List<ThesisRegistration>> regsByTopic = topicIds.isEmpty() ? Map.of()
                : thesisRegistrationRepository.findByTopicIdIn(topicIds).stream()
                    .collect(Collectors.groupingBy(r -> r.getTopic().getId()));
        Map<UUID, List<ThesisSubmission>> subsByTopic = topicIds.isEmpty() ? Map.of()
                : thesisSubmissionRepository.findByTopicIdIn(topicIds).stream()
                    .collect(Collectors.groupingBy(s -> s.getTopic().getId()));

        List<Map<String, Object>> result = topics.stream().map(topic -> {
            UUID supervisorId = topic.getSupervisor() != null ? topic.getSupervisor().getId() : null;
            String supervisorName = (topic.getSupervisor() != null && topic.getSupervisor().getUser() != null)
                    ? topic.getSupervisor().getUser().getFullName() : "Chưa phân công";

            List<ThesisRegistration> regs = regsByTopic.getOrDefault(topic.getId(), List.of());
            List<ThesisSubmission> subs = subsByTopic.getOrDefault(topic.getId(), List.of());

            ThesisRegistration approvedReg = regs.stream()
                    .filter(r -> "APPROVED".equalsIgnoreCase(r.getStatus()))
                    .findFirst().orElse(null);

            ThesisSubmission latestSub = subs.isEmpty() ? null : subs.get(0);

            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", topic.getId());
            map.put("title", topic.getTitle());
            map.put("supervisorId", supervisorId);
            map.put("supervisorName", supervisorName);
            map.put("registrationCount", regs.size());
            map.put("approvedStudentName", approvedReg != null && approvedReg.getStudent() != null && approvedReg.getStudent().getUser() != null
                    ? approvedReg.getStudent().getUser().getFullName() : null);
            map.put("hasSubmission", latestSub != null);
            map.put("score", latestSub != null ? latestSub.getScore() : null);
            return map;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }

    @PostMapping("/theses")
    @Transactional
    public ResponseEntity<Map<String, Object>> createThesis(@RequestBody Map<String, String> payload) {
        String title = payload.get("title");
        if (title == null || title.isBlank()) {
            throw new BadRequestException("Tên đề tài đồ án không được để trống!");
        }
        ThesisTopic topic = new ThesisTopic();
        topic.setTitle(title.trim());

        String supervisorIdStr = payload.get("supervisorId");
        if (supervisorIdStr != null && !supervisorIdStr.isBlank()) {
            topic.setSupervisor(resolveLecturer(UUID.fromString(supervisorIdStr)));
        }

        ThesisTopic saved = thesisTopicRepository.save(topic);
        return ResponseEntity.ok(Map.of(
                "id", saved.getId(),
                "title", saved.getTitle(),
                "message", "Đã tạo đề tài đồ án thành công!"
        ));
    }

    @PutMapping("/theses/{id}")
    @Transactional
    public ResponseEntity<Map<String, Object>> updateThesis(@PathVariable UUID id, @RequestBody Map<String, String> payload) {
        ThesisTopic topic = thesisTopicRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đề tài đồ án!"));

        if (payload.containsKey("title")) {
            String title = payload.get("title");
            if (title == null || title.isBlank()) {
                throw new BadRequestException("Tên đề tài không được để trống!");
            }
            topic.setTitle(title.trim());
        }

        if (payload.containsKey("supervisorId")) {
            String supId = payload.get("supervisorId");
            if (supId == null || supId.isBlank()) {
                topic.setSupervisor(null);
            } else {
                topic.setSupervisor(resolveLecturer(UUID.fromString(supId)));
            }
        }

        thesisTopicRepository.save(topic);
        return ResponseEntity.ok(Map.of("message", "Đã cập nhật đề tài đồ án thành công!"));
    }

    @DeleteMapping("/theses/{id}")
    @Transactional
    public ResponseEntity<Map<String, String>> deleteThesis(@PathVariable UUID id) {
        if (!thesisTopicRepository.existsById(id)) {
            throw new ResourceNotFoundException("Không tìm thấy đề tài đồ án!");
        }
        if (!thesisRegistrationRepository.findByTopicId(id).isEmpty()
                || !thesisSubmissionRepository.findByTopicId(id).isEmpty()) {
            throw new ConflictException("Không thể xóa đề tài đã có sinh viên đăng ký hoặc nộp bài!");
        }
        thesisTopicRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Xóa đề tài thành công!"));
    }

    private Lecturer resolveLecturer(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản giảng viên!"));
        boolean isLecturer = user.getRoles() != null
                && user.getRoles().stream().anyMatch(r -> "LECTURER".equalsIgnoreCase(r.getName()));
        if (!isLecturer) {
            throw new BadRequestException("Người được phân công hướng dẫn phải có vai trò LECTURER!");
        }
        return identityProfileService.getOrCreateLecturer(user, null, null, null);
    }
}
