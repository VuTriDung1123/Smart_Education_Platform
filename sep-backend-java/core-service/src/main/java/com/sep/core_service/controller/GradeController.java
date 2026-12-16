package com.sep.core_service.controller;

import java.util.ArrayList;
import java.util.Comparator;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sep.core_service.entity.Student;
import com.sep.core_service.entity.StudentSubjectGrade;
import com.sep.core_service.entity.Subject;
import com.sep.core_service.exception.BadRequestException;
import com.sep.core_service.exception.ForbiddenException;
import com.sep.core_service.exception.ResourceNotFoundException;
import com.sep.core_service.repository.StudentSubjectGradeRepository;
import com.sep.core_service.repository.SubjectRepository;
import com.sep.core_service.security.SecurityUtils;
import com.sep.core_service.service.GradeService;
import com.sep.core_service.service.IdentityProfileService;

@RestController
@RequestMapping("/api/grades")
public class GradeController {

    @Autowired private GradeService gradeService;
    @Autowired private SubjectRepository subjectRepository;
    @Autowired private StudentSubjectGradeRepository gradeRepository;
    @Autowired private IdentityProfileService identityProfileService;

    @GetMapping("/quick-test")
    public ResponseEntity<Map<String, Object>> testGrade(
            @RequestParam double cc,
            @RequestParam double hk,
            @RequestParam double wcc) {
        if (cc < 0 || cc > 10 || hk < 0 || hk > 10) {
            throw new BadRequestException("Điểm phải nằm trong khoảng 0 - 10!");
        }
        if (wcc < 0 || wcc > 1) {
            throw new BadRequestException("Trọng số phải nằm trong khoảng 0 - 1!");
        }
        double whk = 1.0 - wcc;
        double finalScore10 = gradeService.round1((cc * wcc) + (hk * whk));
        double score4 = gradeService.convertToGrade4(finalScore10);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tong_ket_he_10", finalScore10);
        result.put("quy_doi_he_4", score4);
        result.put("diem_chu", gradeService.convertToGradeLetter(finalScore10));
        result.put("dat", gradeService.isPassing(finalScore10));
        return ResponseEntity.ok(result);
    }

    @PostMapping("/save-final")
    @PreAuthorize("hasAnyRole('LECTURER', 'ADMIN')")
    @Transactional
    public ResponseEntity<Map<String, Object>> saveFinalGrade(
            @RequestParam UUID studentId,
            @RequestParam UUID subjectId,
            @RequestParam double score10,
            @RequestParam String semester) {
        if (score10 < 0.0 || score10 > 10.0) {
            throw new BadRequestException("Điểm tổng kết hệ 10 phải nằm trong khoảng 0.0 - 10.0!");
        }
        if (semester == null || semester.isBlank()) {
            throw new BadRequestException("Học kỳ không được để trống!");
        }

        Student student = identityProfileService.getOrCreateStudentByUserId(studentId);
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy Môn học!"));

        String cleanSemester = semester.trim();
        double rounded10 = gradeService.round1(score10);

        StudentSubjectGrade grade = gradeRepository
                .findByStudentIdAndSubjectIdAndSemester(student.getId(), subject.getId(), cleanSemester)
                .orElseGet(() -> {
                    StudentSubjectGrade g = new StudentSubjectGrade();
                    g.setStudent(student);
                    g.setSubject(subject);
                    g.setSemester(cleanSemester);
                    return g;
                });

        grade.setCreditsAtTime(subject.getCredits());
        grade.setScore10(rounded10);
        grade.setScore4(gradeService.convertToGrade4(rounded10));
        grade.setGradeLetter(gradeService.convertToGradeLetter(rounded10));
        grade = gradeRepository.save(grade);

        gradeService.recalculateAndPersistSummary(student.getId());

        return ResponseEntity.ok(Map.of(
                "id", grade.getId(),
                "score10", grade.getScore10(),
                "score4", grade.getScore4(),
                "gradeLetter", grade.getGradeLetter(),
                "message", "Đã lưu điểm tổng kết và cập nhật bảng điểm tích lũy!"
        ));
    }

    @GetMapping("/transcript/me")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Map<String, Object>> getMyTranscript() {
        return ResponseEntity.ok(buildTranscript(SecurityUtils.currentUserId()));
    }

    @GetMapping("/transcript/{studentId}")
    public ResponseEntity<Map<String, Object>> getStudentTranscript(@PathVariable UUID studentId) {
        boolean isOwner = SecurityUtils.currentUserId().equals(studentId);
        boolean isStaff = SecurityUtils.hasRole("ADMIN") || SecurityUtils.hasRole("LECTURER");
        if (!isOwner && !isStaff) {
            throw new ForbiddenException("Bạn không có quyền xem bảng điểm của sinh viên khác!");
        }
        return ResponseEntity.ok(buildTranscript(studentId));
    }

    private Map<String, Object> buildTranscript(UUID studentUserId) {
        Student student = identityProfileService.getOrCreateStudentByUserId(studentUserId);
        List<StudentSubjectGrade> grades = gradeRepository.findByStudentId(student.getId());
        grades.sort(Comparator.comparing(StudentSubjectGrade::getSemester, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(g -> g.getSubject().getSubjectCode()));

        GradeService.AcademicMetrics metrics = gradeService.computeMetrics(grades);

        List<Map<String, Object>> chiTietDiem = new ArrayList<>();
        for (StudentSubjectGrade g : grades) {
            Map<String, Object> monHoc = new LinkedHashMap<>();
            monHoc.put("hoc_ky", g.getSemester());
            monHoc.put("ma_mon", g.getSubject().getSubjectCode());
            monHoc.put("ten_mon", g.getSubject().getName());
            monHoc.put("tin_chi", g.getCreditsAtTime() != null ? g.getCreditsAtTime() : g.getSubject().getCredits());
            monHoc.put("diem_he_10", g.getScore10());
            monHoc.put("diem_he_4", g.getScore4());
            monHoc.put("diem_chu", g.getGradeLetter());
            monHoc.put("tinh_gpa", !Boolean.FALSE.equals(g.getSubject().getIsCalculatedInGpa()));
            monHoc.put("dat", gradeService.isPassing(g.getScore10()));
            chiTietDiem.add(monHoc);
        }

        Map<String, Object> thongTinSv = new LinkedHashMap<>();
        thongTinSv.put("ma_sinh_vien", student.getStudentCode());
        thongTinSv.put("ho_ten", student.getUser().getFullName());
        thongTinSv.put("chuyen_nganh", student.getUser().getMajor());
        thongTinSv.put("trang_thai", student.getAcademicStatus());

        Map<String, Object> tongKet = new LinkedHashMap<>();
        tongKet.put("tong_tin_chi_tich_luy", metrics.getPassedCredits());
        tongKet.put("tin_chi_tinh_gpa", metrics.getGpaCredits());
        tongKet.put("gpa_he_10", metrics.getGpa10());
        tongKet.put("gpa_he_4", metrics.getGpa4());
        tongKet.put("xep_loai", metrics.getClassification());

        Map<String, Object> transcript = new LinkedHashMap<>();
        transcript.put("thong_tin_sinh_vien", thongTinSv);
        transcript.put("bang_diem_chi_tiet", chiTietDiem);
        transcript.put("tong_ket", tongKet);
        return transcript;
    }
}
