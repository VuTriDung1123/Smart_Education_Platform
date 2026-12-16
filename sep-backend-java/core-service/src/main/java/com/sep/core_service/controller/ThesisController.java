package com.sep.core_service.controller;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.sep.core_service.entity.Lecturer;
import com.sep.core_service.entity.Student;
import com.sep.core_service.entity.ThesisRegistration;
import com.sep.core_service.entity.ThesisSubmission;
import com.sep.core_service.entity.ThesisTopic;
import com.sep.core_service.entity.User;
import com.sep.core_service.exception.BadRequestException;
import com.sep.core_service.exception.ConflictException;
import com.sep.core_service.exception.ResourceNotFoundException;
import com.sep.core_service.repository.ThesisRegistrationRepository;
import com.sep.core_service.repository.ThesisSubmissionRepository;
import com.sep.core_service.repository.ThesisTopicRepository;
import com.sep.core_service.repository.UserRepository;
import com.sep.core_service.security.SecurityUtils;
import com.sep.core_service.service.FileUploadService;
import com.sep.core_service.service.IdentityProfileService;

@RestController
@RequestMapping("/api/thesis")
public class ThesisController {

    @Autowired private ThesisTopicRepository topicRepository;
    @Autowired private ThesisRegistrationRepository registrationRepository;
    @Autowired private ThesisSubmissionRepository submissionRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private IdentityProfileService identityProfileService;
    @Autowired private FileUploadService fileUploadService;

    @GetMapping("/topics")
    public ResponseEntity<List<Map<String, Object>>> getAllTopics() {
        UUID currentUserId = SecurityUtils.currentUserId();
        boolean isStudent = SecurityUtils.hasRole("STUDENT");

        Map<UUID, ThesisRegistration> myRegByTopic = isStudent
                ? registrationRepository.findByStudentId(currentUserId).stream()
                    .collect(Collectors.toMap(r -> r.getTopic().getId(), r -> r, (a, b) -> a))
                : Map.of();

        List<ThesisTopic> topics = topicRepository.findAll();
        List<Map<String, Object>> result = topics.stream().map(t -> {
            boolean taken = registrationRepository.existsByTopicIdAndStatus(t.getId(), "APPROVED");
            ThesisRegistration myReg = myRegByTopic.get(t.getId());

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("title", t.getTitle());
            m.put("supervisorId", t.getSupervisor() != null ? t.getSupervisor().getId() : null);
            m.put("supervisorName", t.getSupervisor() != null && t.getSupervisor().getUser() != null
                    ? t.getSupervisor().getUser().getFullName() : "Chưa phân công");
            m.put("supervisorDegree", t.getSupervisor() != null ? t.getSupervisor().getDegree() : null);
            m.put("isTaken", taken);
            m.put("myStatus", myReg != null ? myReg.getStatus() : null);
            return m;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<List<Map<String, Object>>> getMyTheses() {
        Student student = identityProfileService.getOrCreateStudentByUserId(SecurityUtils.currentUserId());
        List<ThesisRegistration> regs = registrationRepository.findByStudentId(student.getId());
        Map<UUID, ThesisSubmission> subsByTopic = submissionRepository.findByStudentId(student.getId()).stream()
                .collect(Collectors.toMap(s -> s.getTopic().getId(), s -> s, (a, b) -> a));

        List<Map<String, Object>> result = regs.stream().map(r -> {
            ThesisTopic t = r.getTopic();
            ThesisSubmission sub = subsByTopic.get(t.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("registrationId", r.getId());
            m.put("topicId", t.getId());
            m.put("title", t.getTitle());
            m.put("supervisorName", t.getSupervisor() != null && t.getSupervisor().getUser() != null
                    ? t.getSupervisor().getUser().getFullName() : "Chưa phân công");
            m.put("status", r.getStatus());
            m.put("registeredAt", r.getRegisteredAt());
            m.put("note", r.getNote());
            if (sub != null) {
                m.put("submissionId", sub.getId());
                m.put("fileUrl", sub.getFileUrl());
                m.put("score", sub.getScore());
                m.put("feedback", sub.getFeedback());
                m.put("submittedAt", sub.getSubmittedAt());
                m.put("gradedAt", sub.getGradedAt());
            }
            return m;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }

    @PostMapping("/topics/create")
    @PreAuthorize("hasAnyRole('ADMIN', 'LECTURER')")
    @Transactional
    public ResponseEntity<Map<String, Object>> createTopic(@RequestParam String title) {
        if (title == null || title.isBlank()) {
            throw new BadRequestException("Tên đề tài không được để trống!");
        }
        ThesisTopic topic = new ThesisTopic();
        topic.setTitle(title.trim());

        if (SecurityUtils.hasRole("LECTURER")) {
            User user = userRepository.findById(SecurityUtils.currentUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giảng viên!"));
            Lecturer lecturer = identityProfileService.getOrCreateLecturer(user, null, null, null);
            topic.setSupervisor(lecturer);
        }

        ThesisTopic saved = topicRepository.save(topic);
        return ResponseEntity.ok(Map.of(
                "id", saved.getId(),
                "title", saved.getTitle(),
                "message", "Đã tạo đề tài đồ án thành công!"
        ));
    }

    @PostMapping("/register")
    @PreAuthorize("hasRole('STUDENT')")
    @Transactional
    public ResponseEntity<Map<String, Object>> registerTopic(@RequestParam UUID topicId) {
        ThesisTopic topic = topicRepository.findById(topicId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đề tài!"));
        Student student = identityProfileService.getOrCreateStudentByUserId(SecurityUtils.currentUserId());

        if (registrationRepository.existsByStudentIdAndStatus(student.getId(), "APPROVED")) {
            throw new ConflictException("Bạn đã có một đề tài đồ án được duyệt!");
        }
        if (registrationRepository.existsByTopicIdAndStatus(topicId, "APPROVED")) {
            throw new ConflictException("Đề tài này đã có sinh viên khác được duyệt!");
        }
        if (registrationRepository.existsByTopicIdAndStudentId(topicId, student.getId())) {
            throw new ConflictException("Bạn đã đăng ký đề tài này rồi!");
        }

        ThesisRegistration reg = new ThesisRegistration();
        reg.setTopic(topic);
        reg.setStudent(student);
        reg.setStatus("PENDING");
        reg = registrationRepository.save(reg);

        return ResponseEntity.ok(Map.of(
                "registrationId", reg.getId(),
                "topicId", topicId,
                "status", reg.getStatus(),
                "message", "Đăng ký đề tài thành công! Vui lòng chờ Giảng viên hướng dẫn duyệt."
        ));
    }

    @PostMapping(value = "/submit", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('STUDENT')")
    @Transactional
    public ResponseEntity<Map<String, Object>> submitThesis(
            @RequestParam UUID topicId,
            @RequestParam("file") MultipartFile file) {
        ThesisTopic topic = topicRepository.findById(topicId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đề tài!"));
        Student student = identityProfileService.getOrCreateStudentByUserId(SecurityUtils.currentUserId());

        ThesisRegistration reg = registrationRepository.findByTopicIdAndStudentId(topicId, student.getId())
                .orElseThrow(() -> new BadRequestException("Bạn chưa đăng ký đề tài này!"));
        if (!"APPROVED".equalsIgnoreCase(reg.getStatus())) {
            throw new BadRequestException("Đề tài phải được Giảng viên hướng dẫn DUYỆT (APPROVED) trước khi nộp báo cáo!");
        }

        Optional<ThesisSubmission> existingOpt = submissionRepository.findByTopicIdAndStudentId(topicId, student.getId());
        if (existingOpt.isPresent() && existingOpt.get().getGradedAt() != null) {
            throw new BadRequestException("Báo cáo đồ án này đã được chấm điểm, không thể nộp lại!");
        }

        String fileUrl = fileUploadService.uploadDocument(file, "sep_thesis_submissions");

        ThesisSubmission submission = existingOpt.orElseGet(() -> {
            ThesisSubmission s = new ThesisSubmission();
            s.setTopic(topic);
            s.setStudent(student);
            return s;
        });
        submission.setFileUrl(fileUrl);
        submission.setSubmittedAt(LocalDateTime.now());
        submission = submissionRepository.save(submission);

        return ResponseEntity.ok(Map.of(
                "submissionId", submission.getId(),
                "fileUrl", fileUrl,
                "message", "Đã tải lên và nộp báo cáo đồ án thành công!"
        ));
    }
}
