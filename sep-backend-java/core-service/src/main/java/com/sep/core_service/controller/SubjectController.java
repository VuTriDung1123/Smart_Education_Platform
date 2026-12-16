package com.sep.core_service.controller;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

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

import com.sep.core_service.dto.admin.SubjectRequest;
import com.sep.core_service.entity.Subject;
import com.sep.core_service.exception.BadRequestException;
import com.sep.core_service.exception.ConflictException;
import com.sep.core_service.exception.ResourceNotFoundException;
import com.sep.core_service.repository.ClassroomRepository;
import com.sep.core_service.repository.StudentSubjectGradeRepository;
import com.sep.core_service.repository.SubjectRepository;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/subjects")
public class SubjectController {

    @Autowired private SubjectRepository subjectRepository;
    @Autowired private ClassroomRepository classroomRepository;
    @Autowired private StudentSubjectGradeRepository studentSubjectGradeRepository;

    @GetMapping
    public ResponseEntity<List<Subject>> getAllSubjects() {
        return ResponseEntity.ok(subjectRepository.findAll());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ResponseEntity<Subject> createSubject(@Valid @RequestBody SubjectRequest req) {
        String code = req.getSubjectCode().trim();
        if (subjectRepository.existsBySubjectCode(code)) {
            throw new ConflictException("Mã học phần '" + code + "' đã tồn tại!");
        }

        Subject subject = new Subject();
        applySubjectFields(subject, req, null);
        return ResponseEntity.ok(subjectRepository.save(subject));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ResponseEntity<Subject> updateSubject(@PathVariable UUID id, @Valid @RequestBody SubjectRequest req) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy môn học!"));

        String code = req.getSubjectCode().trim();
        if (!code.equalsIgnoreCase(subject.getSubjectCode()) && subjectRepository.existsBySubjectCode(code)) {
            throw new ConflictException("Mã học phần '" + code + "' đã tồn tại!");
        }

        applySubjectFields(subject, req, id);
        return ResponseEntity.ok(subjectRepository.save(subject));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ResponseEntity<Map<String, String>> deleteSubject(@PathVariable UUID id) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy môn học!"));

        if (classroomRepository.countBySubjectId(id) > 0) {
            throw new ConflictException("Không thể xóa học phần vì đang có lớp học phần được mở!");
        }
        if (studentSubjectGradeRepository.existsBySubjectId(id)) {
            throw new ConflictException("Không thể xóa học phần vì đã có dữ liệu bảng điểm sinh viên!");
        }

        // Detach self-references cleanly before deleting
        for (Subject other : subjectRepository.findAll()) {
            boolean modified = other.getPreviousSubjects().remove(subject)
                    | other.getPrerequisiteSubjects().remove(subject)
                    | other.getCorequisiteSubjects().remove(subject);
            if (modified) {
                subjectRepository.save(other);
            }
        }
        subject.getPreviousSubjects().clear();
        subject.getPrerequisiteSubjects().clear();
        subject.getCorequisiteSubjects().clear();
        subjectRepository.delete(subject);

        return ResponseEntity.ok(Map.of("message", "Đã xóa học phần thành công!"));
    }

    private void applySubjectFields(Subject subject, SubjectRequest req, UUID selfId) {
        subject.setSubjectCode(req.getSubjectCode().trim());
        subject.setName(req.getName().trim());
        subject.setCredits(req.getCredits());
        subject.setIsElective(Boolean.TRUE.equals(req.getIsElective()));
        subject.setIsCalculatedInGpa(req.getIsCalculatedInGpa() != null ? req.getIsCalculatedInGpa() : true);
        subject.setCategory(req.getCategory() != null && !req.getCategory().isBlank() ? req.getCategory().trim() : "Chuyên ngành");
        subject.setElectiveGroupName(req.getElectiveGroupName() != null && !req.getElectiveGroupName().isBlank() ? req.getElectiveGroupName().trim() : null);
        subject.setRequiredElectiveCredits(req.getRequiredElectiveCredits());
        subject.setDescription(req.getDescription());

        if (req.getPreviousSubjectIds() != null) {
            subject.setPreviousSubjects(resolveRelatedSubjects(req.getPreviousSubjectIds(), selfId));
        }
        if (req.getPrerequisiteSubjectIds() != null) {
            subject.setPrerequisiteSubjects(resolveRelatedSubjects(req.getPrerequisiteSubjectIds(), selfId));
        }
        if (req.getCorequisiteSubjectIds() != null) {
            subject.setCorequisiteSubjects(resolveRelatedSubjects(req.getCorequisiteSubjectIds(), selfId));
        }
    }

    private Set<Subject> resolveRelatedSubjects(List<UUID> ids, UUID selfId) {
        Set<Subject> set = new HashSet<>();
        for (UUID relatedId : ids) {
            if (relatedId == null) continue;
            if (selfId != null && selfId.equals(relatedId)) {
                throw new BadRequestException("Một môn học không thể tự làm điều kiện ràng buộc cho chính nó!");
            }
            Subject related = subjectRepository.findById(relatedId)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy môn học điều kiện với ID: " + relatedId));
            set.add(related);
        }
        return set;
    }
}
