package com.sep.core_service.controller;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.sep.core_service.dto.lecturer.AnnouncementRequest;
import com.sep.core_service.entity.Announcement;
import com.sep.core_service.entity.Classroom;
import com.sep.core_service.entity.Enrollment;
import com.sep.core_service.entity.GradeComponent;
import com.sep.core_service.entity.GradeScore;
import com.sep.core_service.entity.StudentSubjectGrade;
import com.sep.core_service.entity.User;
import com.sep.core_service.exception.BadRequestException;
import com.sep.core_service.exception.ResourceNotFoundException;
import com.sep.core_service.repository.AnnouncementRepository;
import com.sep.core_service.repository.ClassroomRepository;
import com.sep.core_service.repository.EnrollmentRepository;
import com.sep.core_service.repository.GradeComponentRepository;
import com.sep.core_service.repository.GradeScoreRepository;
import com.sep.core_service.repository.StudentSubjectGradeRepository;
import com.sep.core_service.repository.UserRepository;
import com.sep.core_service.security.SecurityUtils;
import com.sep.core_service.service.ClassroomOwnershipService;
import com.sep.core_service.service.GradeService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/lecturer/actions")
@PreAuthorize("hasAnyRole('LECTURER', 'ADMIN')")
public class LecturerActionController {

    @Autowired private AnnouncementRepository announcementRepository;
    @Autowired private ClassroomRepository classroomRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private GradeScoreRepository gradeScoreRepository;
    @Autowired private GradeComponentRepository gradeComponentRepository;
    @Autowired private StudentSubjectGradeRepository studentSubjectGradeRepository;
    @Autowired private ClassroomOwnershipService ownershipService;
    @Autowired private GradeService gradeService;

    // ==========================================
    // 1. GỬI & LẤY THÔNG BÁO LỚP HỌC (DTO SẠCH, CHỐNG LỘ HASH & GIẢ DANH)
    // ==========================================
    @GetMapping("/classes/{classId}/announcements")
    public ResponseEntity<List<Map<String, Object>>> getAnnouncements(@PathVariable UUID classId) {
        ownershipService.getClassroomAndVerifyLecturer(classId);
        List<Map<String, Object>> result = announcementRepository.findByClassroomIdOrderByCreatedAtDesc(classId).stream()
                .map(this::toAnnouncementDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    @PostMapping("/classes/{classId}/announcements")
    @Transactional
    public ResponseEntity<Map<String, Object>> createAnnouncement(
            @PathVariable UUID classId,
            @Valid @RequestBody AnnouncementRequest dto) {
        Classroom classroom = ownershipService.getClassroomAndVerifyLecturer(classId);
        User sender = userRepository.findById(SecurityUtils.currentUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản giảng viên!"));

        Announcement announcement = new Announcement();
        announcement.setClassroom(classroom);
        announcement.setSender(sender);
        announcement.setTitle(dto.getTitle().trim());
        announcement.setContent(dto.getContent().trim());
        Announcement saved = announcementRepository.save(announcement);

        return ResponseEntity.ok(toAnnouncementDto(saved));
    }

    // ==========================================
    // 2. KHÓA BẢNG ĐIỂM & ĐỒNG BỘ TRANSCRIPT + ACADEMIC SUMMARY (SRS MỤC 8)
    // ==========================================
    @PutMapping("/classes/{classId}/lock")
    @Transactional
    public ResponseEntity<Map<String, Object>> lockGrades(@PathVariable UUID classId) {
        Classroom classroom = ownershipService.getClassroomAndVerifyLecturer(classId);
        if (Boolean.TRUE.equals(classroom.getIsLocked())) {
            throw new BadRequestException("Bảng điểm của lớp này đã được khóa trước đó!");
        }

        classroom.setIsLocked(true);
        classroomRepository.save(classroom);

        String semesterLabel = buildSemesterLabel(classroom);
        List<Enrollment> enrollments = enrollmentRepository.findByCourseClassIdAndStatus(classId, "ENROLLED");
        List<UUID> enrollmentIds = enrollments.stream().map(Enrollment::getId).collect(Collectors.toList());
        Map<UUID, List<GradeScore>> scoresByEnrollment = enrollmentIds.isEmpty() ? Map.of()
                : gradeScoreRepository.findByEnrollmentIdIn(enrollmentIds).stream()
                    .collect(Collectors.groupingBy(gs -> gs.getEnrollment().getId()));

        int finalizedCount = 0;
        int passedCount = 0;
        int failedCount = 0;

        for (Enrollment e : enrollments) {
            List<GradeScore> scores = scoresByEnrollment.getOrDefault(e.getId(), List.of());
            if (scores.isEmpty()) continue;

            double score10 = gradeService.calculateFinalScore(scores);
            double score4 = gradeService.convertToGrade4(score10);
            String letter = gradeService.convertToGradeLetter(score10);

            StudentSubjectGrade ssg = studentSubjectGradeRepository
                    .findByStudentIdAndSubjectIdAndSemester(e.getStudent().getId(), classroom.getSubject().getId(), semesterLabel)
                    .orElseGet(() -> {
                        StudentSubjectGrade g = new StudentSubjectGrade();
                        g.setStudent(e.getStudent());
                        g.setSubject(classroom.getSubject());
                        g.setSemester(semesterLabel);
                        return g;
                    });

            ssg.setCreditsAtTime(classroom.getSubject().getCredits());
            ssg.setScore10(score10);
            ssg.setScore4(score4);
            ssg.setGradeLetter(letter);
            studentSubjectGradeRepository.save(ssg);

            gradeService.recalculateAndPersistSummary(e.getStudent().getId());

            finalizedCount++;
            if (gradeService.isPassing(score10)) passedCount++;
            else failedCount++;
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("locked", true);
        result.put("finalizedCount", finalizedCount);
        result.put("passedCount", passedCount);
        result.put("failedCount", failedCount);
        result.put("message", "Đã khóa bảng điểm & đồng bộ kết quả học tập cho " + finalizedCount + " sinh viên!");
        return ResponseEntity.ok(result);
    }

    // ==========================================
    // 3. EXPORT ĐIỂM THẬT TỪ ENROLLMENT RA EXCEL (.xlsx)
    // ==========================================
    @GetMapping("/classes/{classId}/export-grades")
    public ResponseEntity<byte[]> exportGrades(@PathVariable UUID classId) {
        Classroom classroom = ownershipService.getClassroomAndVerifyLecturer(classId);

        List<Enrollment> enrollments = enrollmentRepository.findByCourseClassIdAndStatus(classId, "ENROLLED");
        enrollments.sort(Comparator.comparing(e -> e.getStudent().getStudentCode() != null ? e.getStudent().getStudentCode() : ""));

        List<UUID> enrollmentIds = enrollments.stream().map(Enrollment::getId).collect(Collectors.toList());
        Map<UUID, List<GradeScore>> scoresByEnrollment = enrollmentIds.isEmpty() ? Map.of()
                : gradeScoreRepository.findByEnrollmentIdIn(enrollmentIds).stream()
                    .collect(Collectors.groupingBy(gs -> gs.getEnrollment().getId()));

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("BangDiem");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("MSSV");
            header.createCell(1).setCellValue("Họ và Tên");
            header.createCell(2).setCellValue("Điểm Quá Trình");
            header.createCell(3).setCellValue("Điểm Thi");

            int rowIdx = 1;
            for (Enrollment e : enrollments) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(e.getStudent().getStudentCode() != null ? e.getStudent().getStudentCode() : "");
                row.createCell(1).setCellValue(e.getStudent().getUser().getFullName() != null ? e.getStudent().getUser().getFullName() : "");

                Double pScore = null;
                Double fScore = null;
                for (GradeScore gs : scoresByEnrollment.getOrDefault(e.getId(), List.of())) {
                    if (gs.getComponent() == null || gs.getComponent().getName() == null) continue;
                    String cName = gs.getComponent().getName().toUpperCase();
                    if (cName.contains("QUÁ TRÌNH") || cName.contains("CHUYÊN CẦN")) pScore = gs.getScore();
                    else if (cName.contains("THI") || cName.contains("CUỐI KỲ")) fScore = gs.getScore();
                }

                if (pScore != null) row.createCell(2).setCellValue(pScore);
                else row.createCell(2).setCellValue("");

                if (fScore != null) row.createCell(3).setCellValue(fScore);
                else row.createCell(3).setCellValue("");
            }

            for (int c = 0; c < 4; c++) sheet.autoSizeColumn(c);

            workbook.write(out);
            String safeCode = classroom.getClassCode().replaceAll("[^A-Za-z0-9_-]", "_");
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=BangDiem_" + safeCode + ".xlsx")
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(out.toByteArray());
        } catch (Exception e) {
            throw new BadRequestException("Lỗi xuất file Excel: " + e.getMessage());
        }
    }

    // ==========================================
    // 4. IMPORT ĐIỂM THẬT TỪ EXCEL (.xlsx) BẰNG APACHE POI
    // ==========================================
    @PostMapping("/classes/{classId}/import-grades")
    @Transactional
    public ResponseEntity<Map<String, Object>> importGrades(
            @PathVariable UUID classId,
            @RequestParam("file") MultipartFile file) {
        Classroom classroom = ownershipService.getClassroomAndVerifyLecturer(classId);
        if (Boolean.TRUE.equals(classroom.getIsLocked())) {
            throw new BadRequestException("Bảng điểm đã bị khóa, không thể import điểm!");
        }
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File Excel đang trống!");
        }
        String fileName = file.getOriginalFilename();
        if (fileName == null || !fileName.toLowerCase().endsWith(".xlsx")) {
            throw new BadRequestException("Chỉ hỗ trợ file Excel định dạng .xlsx!");
        }

        GradeComponent processComp = gradeComponentRepository.findByNameIgnoreCase(LecturerController.COMP_PROCESS)
                .orElseGet(() -> {
                    GradeComponent gc = new GradeComponent();
                    gc.setName(LecturerController.COMP_PROCESS);
                    gc.setWeight(0.4);
                    return gradeComponentRepository.save(gc);
                });
        GradeComponent finalComp = gradeComponentRepository.findByNameIgnoreCase(LecturerController.COMP_FINAL)
                .orElseGet(() -> {
                    GradeComponent gc = new GradeComponent();
                    gc.setName(LecturerController.COMP_FINAL);
                    gc.setWeight(0.6);
                    return gradeComponentRepository.save(gc);
                });

        Map<String, Enrollment> byStudentCode = new HashMap<>();
        for (Enrollment e : enrollmentRepository.findByCourseClassIdAndStatus(classId, "ENROLLED")) {
            if (e.getStudent().getStudentCode() != null) {
                byStudentCode.put(e.getStudent().getStudentCode().trim().toUpperCase(), e);
            }
        }

        int updatedCount = 0;
        int skippedCount = 0;
        List<String> errors = new ArrayList<>();

        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();
            FormulaEvaluator evaluator = workbook.getCreationHelper().createFormulaEvaluator();

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String mssv = formatter.formatCellValue(row.getCell(0), evaluator).trim();
                String rawProcess = formatter.formatCellValue(row.getCell(2), evaluator).trim();
                String rawFinal = formatter.formatCellValue(row.getCell(3), evaluator).trim();

                if (mssv.isEmpty() && rawProcess.isEmpty() && rawFinal.isEmpty()) continue;

                Enrollment enrollment = byStudentCode.get(mssv.toUpperCase());
                if (enrollment == null) {
                    skippedCount++;
                    errors.add("Dòng " + (i + 1) + ": MSSV '" + mssv + "' không thuộc lớp này");
                    continue;
                }

                try {
                    Double pVal = parseOptionalScore(rawProcess);
                    Double fVal = parseOptionalScore(rawFinal);
                    if (pVal == null && fVal == null) {
                        skippedCount++;
                        continue;
                    }
                    if (pVal != null) upsertScore(enrollment, processComp, pVal);
                    if (fVal != null) upsertScore(enrollment, finalComp, fVal);
                    updatedCount++;
                } catch (IllegalArgumentException ex) {
                    skippedCount++;
                    errors.add("Dòng " + (i + 1) + " (" + mssv + "): " + ex.getMessage());
                }
            }
        } catch (BadRequestException e) {
            throw e;
        } catch (Exception e) {
            throw new BadRequestException("Lỗi đọc file Excel điểm: " + e.getMessage());
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("updatedCount", updatedCount);
        response.put("skippedCount", skippedCount);
        response.put("errors", errors);
        response.put("message", "Đã import điểm cho " + updatedCount + " sinh viên"
                + (skippedCount > 0 ? " (bỏ qua " + skippedCount + " dòng)." : "!"));
        return ResponseEntity.ok(response);
    }

    private Double parseOptionalScore(String raw) {
        if (raw == null || raw.isBlank()) return null;
        double val;
        try {
            val = Double.parseDouble(raw.replace(",", "."));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Điểm không phải số hợp lệ ('" + raw + "')");
        }
        if (val < 0.0 || val > 10.0) {
            throw new IllegalArgumentException("Điểm phải nằm trong khoảng 0 - 10 (" + val + ")");
        }
        return gradeService.round1(val);
    }

    private void upsertScore(Enrollment enrollment, GradeComponent comp, double val) {
        GradeScore gs = gradeScoreRepository.findByEnrollmentIdAndComponentId(enrollment.getId(), comp.getId())
                .orElseGet(() -> {
                    GradeScore s = new GradeScore();
                    s.setEnrollment(enrollment);
                    s.setComponent(comp);
                    return s;
                });
        gs.setScore(val);
        gradeScoreRepository.save(gs);
    }

    private String buildSemesterLabel(Classroom classroom) {
        String label = ((classroom.getSemester() != null ? classroom.getSemester().trim() : "HK1")
                + " " + (classroom.getAcademicYear() != null ? classroom.getAcademicYear().trim() : "2025-2026")).trim();
        return label.length() > 20 ? label.substring(0, 20) : label;
    }

    private Map<String, Object> toAnnouncementDto(Announcement a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("classId", a.getClassroom() != null ? a.getClassroom().getId() : null);
        m.put("title", a.getTitle());
        m.put("content", a.getContent());
        m.put("senderName", a.getSender() != null ? a.getSender().getFullName() : "Hệ thống");
        m.put("createdAt", a.getCreatedAt());
        return m;
    }
}
