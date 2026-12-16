package com.sep.core_service.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sep.core_service.entity.AcademicSummary;
import com.sep.core_service.entity.GradeScore;
import com.sep.core_service.entity.Student;
import com.sep.core_service.entity.StudentSubjectGrade;
import com.sep.core_service.exception.ResourceNotFoundException;
import com.sep.core_service.repository.AcademicSummaryRepository;
import com.sep.core_service.repository.StudentRepository;
import com.sep.core_service.repository.StudentSubjectGradeRepository;

import lombok.Builder;
import lombok.Getter;

@Service
public class GradeService {

    @Autowired private StudentSubjectGradeRepository studentSubjectGradeRepository;
    @Autowired private AcademicSummaryRepository academicSummaryRepository;
    @Autowired private StudentRepository studentRepository;

    /**
     * SRS 5.1 Standard 4.0 Scale Conversion
     */
    public double convertToGrade4(double score10) {
        double rounded = round1(score10);
        if (rounded >= 8.5) return 4.0;
        if (rounded >= 8.0) return 3.5;
        if (rounded >= 7.0) return 3.0;
        if (rounded >= 6.5) return 2.5;
        if (rounded >= 5.5) return 2.0;
        if (rounded >= 5.0) return 1.5;
        if (rounded >= 4.0) return 1.0;
        return 0.0;
    }

    /**
     * SRS 5.1 Standard Letter Grade Conversion
     */
    public String convertToGradeLetter(double score10) {
        double rounded = round1(score10);
        if (rounded >= 8.5) return "A";
        if (rounded >= 8.0) return "B+";
        if (rounded >= 7.0) return "B";
        if (rounded >= 6.5) return "C+";
        if (rounded >= 5.5) return "C";
        if (rounded >= 5.0) return "D+";
        if (rounded >= 4.0) return "D";
        return "F";
    }

    public boolean isPassing(Double score10) {
        return score10 != null && round1(score10) >= 4.0;
    }

    /**
     * Weighted final score on 10-point scale, rounded to 1 decimal place (SRS 5.1)
     */
    public double calculateFinalScore(List<GradeScore> scores) {
        if (scores == null || scores.isEmpty()) return 0.0;
        double finalScore = 0.0;
        for (GradeScore gs : scores) {
            if (gs == null || gs.getScore() == null || gs.getComponent() == null || gs.getComponent().getWeight() == null) {
                continue;
            }
            finalScore += gs.getScore() * gs.getComponent().getWeight();
        }
        return round1(Math.min(10.0, Math.max(0.0, finalScore)));
    }

    public String classifyAcademicStanding(double gpa4, int passedCredits) {
        if (passedCredits <= 0) return "Chưa xếp loại";
        if (gpa4 >= 3.6) return "Xuất sắc";
        if (gpa4 >= 3.2) return "Giỏi";
        if (gpa4 >= 2.5) return "Khá";
        if (gpa4 >= 2.0) return "Trung bình";
        return "Yếu";
    }

    public double round1(double val) {
        return Math.round(val * 10.0) / 10.0;
    }

    public double round2(double val) {
        return Math.round(val * 100.0) / 100.0;
    }

    /**
     * Computes accurate GPA4, GPA10 and passed credits:
     * - Deduplicates retaken subjects by keeping the highest score10 per subject
     * - Excludes non-GPA subjects (isCalculatedInGpa == false) from GPA calculation
     * - Counts only passing subjects (score10 >= 4.0) toward passed credits
     */
    public AcademicMetrics computeMetrics(List<StudentSubjectGrade> allGrades) {
        if (allGrades == null || allGrades.isEmpty()) {
            return AcademicMetrics.builder()
                    .gpa4(0.0)
                    .gpa10(0.0)
                    .passedCredits(0)
                    .gpaCredits(0)
                    .classification("Chưa xếp loại")
                    .bestBySubject(Map.of())
                    .build();
        }

        // Best attempt per subject (retake deduplication)
        Map<UUID, StudentSubjectGrade> bestBySubject = new LinkedHashMap<>();
        for (StudentSubjectGrade g : allGrades) {
            if (g.getSubject() == null || g.getScore10() == null) continue;
            UUID subId = g.getSubject().getId();
            StudentSubjectGrade existing = bestBySubject.get(subId);
            if (existing == null || g.getScore10() > existing.getScore10()) {
                bestBySubject.put(subId, g);
            }
        }

        int passedCredits = 0;
        int gpaCredits = 0;
        double weightedScore4 = 0.0;
        double weightedScore10 = 0.0;

        for (StudentSubjectGrade g : bestBySubject.values()) {
            int credits = g.getCreditsAtTime() != null
                    ? g.getCreditsAtTime()
                    : (g.getSubject().getCredits() != null ? g.getSubject().getCredits() : 0);

            if (isPassing(g.getScore10())) {
                passedCredits += credits;
            }

            boolean countsForGpa = !Boolean.FALSE.equals(g.getSubject().getIsCalculatedInGpa());
            if (countsForGpa && credits > 0) {
                double s10 = round1(g.getScore10());
                double s4 = g.getScore4() != null ? g.getScore4() : convertToGrade4(s10);
                gpaCredits += credits;
                weightedScore10 += s10 * credits;
                weightedScore4 += s4 * credits;
            }
        }

        double gpa4 = gpaCredits > 0 ? round2(weightedScore4 / gpaCredits) : 0.0;
        double gpa10 = gpaCredits > 0 ? round2(weightedScore10 / gpaCredits) : 0.0;

        return AcademicMetrics.builder()
                .gpa4(gpa4)
                .gpa10(gpa10)
                .passedCredits(passedCredits)
                .gpaCredits(gpaCredits)
                .classification(classifyAcademicStanding(gpa4, passedCredits))
                .bestBySubject(bestBySubject)
                .build();
    }

    @Transactional
    public AcademicSummary recalculateAndPersistSummary(UUID studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ sinh viên!"));

        List<StudentSubjectGrade> grades = studentSubjectGradeRepository.findByStudentId(studentId);
        AcademicMetrics metrics = computeMetrics(grades);

        AcademicSummary summary = academicSummaryRepository.findByStudentId(studentId)
                .orElseGet(() -> {
                    AcademicSummary s = new AcademicSummary();
                    s.setStudent(student);
                    return s;
                });

        summary.setCumulativeGpa4(metrics.getGpa4());
        summary.setTotalCreditsPassed(metrics.getPassedCredits());
        return academicSummaryRepository.save(summary);
    }

    @Getter
    @Builder
    public static class AcademicMetrics {
        private final double gpa4;
        private final double gpa10;
        private final int passedCredits;
        private final int gpaCredits;
        private final String classification;
        private final Map<UUID, StudentSubjectGrade> bestBySubject;
    }
}
