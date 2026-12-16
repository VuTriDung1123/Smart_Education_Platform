package com.sep.core_service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.sep.core_service.entity.GradeComponent;
import com.sep.core_service.entity.GradeScore;
import com.sep.core_service.entity.StudentSubjectGrade;
import com.sep.core_service.entity.Subject;
import com.sep.core_service.service.GradeService;

class GradeServiceTest {

    private final GradeService gradeService = new GradeService();

    @Test
    @DisplayName("SRS 5.1: Verify every boundary of 10-to-4 scale and Letter grade conversion")
    void testAllGradeBoundaries() {
        assertEquals(4.0, gradeService.convertToGrade4(10.0));
        assertEquals("A", gradeService.convertToGradeLetter(10.0));
        assertEquals(4.0, gradeService.convertToGrade4(8.5));
        assertEquals("A", gradeService.convertToGradeLetter(8.5));
        assertEquals(4.0, gradeService.convertToGrade4(8.46)); // rounds to 8.5 -> A
        assertEquals("A", gradeService.convertToGradeLetter(8.46));

        assertEquals(3.5, gradeService.convertToGrade4(8.4));
        assertEquals("B+", gradeService.convertToGradeLetter(8.4));
        assertEquals(3.5, gradeService.convertToGrade4(8.0));
        assertEquals("B+", gradeService.convertToGradeLetter(8.0));

        assertEquals(3.0, gradeService.convertToGrade4(7.9));
        assertEquals("B", gradeService.convertToGradeLetter(7.9));
        assertEquals(3.0, gradeService.convertToGrade4(7.0));
        assertEquals("B", gradeService.convertToGradeLetter(7.0));

        assertEquals(2.5, gradeService.convertToGrade4(6.9));
        assertEquals("C+", gradeService.convertToGradeLetter(6.9));
        assertEquals(2.5, gradeService.convertToGrade4(6.5));
        assertEquals("C+", gradeService.convertToGradeLetter(6.5));

        assertEquals(2.0, gradeService.convertToGrade4(6.4));
        assertEquals("C", gradeService.convertToGradeLetter(6.4));
        assertEquals(2.0, gradeService.convertToGrade4(5.5));
        assertEquals("C", gradeService.convertToGradeLetter(5.5));

        assertEquals(1.5, gradeService.convertToGrade4(5.4));
        assertEquals("D+", gradeService.convertToGradeLetter(5.4));
        assertEquals(1.5, gradeService.convertToGrade4(5.0));
        assertEquals("D+", gradeService.convertToGradeLetter(5.0));

        assertEquals(1.0, gradeService.convertToGrade4(4.9));
        assertEquals("D", gradeService.convertToGradeLetter(4.9));
        assertEquals(1.0, gradeService.convertToGrade4(4.0));
        assertEquals("D", gradeService.convertToGradeLetter(4.0));
        assertEquals(1.0, gradeService.convertToGrade4(3.96)); // rounds to 4.0 -> D
        assertTrue(gradeService.isPassing(3.96));

        assertEquals(0.0, gradeService.convertToGrade4(3.9));
        assertEquals("F", gradeService.convertToGradeLetter(3.9));
        assertFalse(gradeService.isPassing(3.9));
        assertEquals(0.0, gradeService.convertToGrade4(0.0));
        assertEquals("F", gradeService.convertToGradeLetter(0.0));
        assertFalse(gradeService.isPassing(null));
    }

    @Test
    @DisplayName("SRS 5.1: Weighted final score calculation (40% Process + 60% Final) rounded to 1 decimal")
    void testCalculateFinalScore() {
        GradeComponent process = new GradeComponent();
        process.setName("ĐIỂM QUÁ TRÌNH");
        process.setWeight(0.4);

        GradeComponent fin = new GradeComponent();
        fin.setName("ĐIỂM THI CUỐI KỲ");
        fin.setWeight(0.6);

        GradeScore s1 = new GradeScore();
        s1.setComponent(process);
        s1.setScore(8.2);

        GradeScore s2 = new GradeScore();
        s2.setComponent(fin);
        s2.setScore(8.7);

        // 8.2 * 0.4 + 8.7 * 0.6 = 3.28 + 5.22 = 8.5
        assertEquals(8.5, gradeService.calculateFinalScore(List.of(s1, s2)));
    }

    @Test
    @DisplayName("computeMetrics excludes non-GPA subjects from GPA, excludes F from passed credits, and deduplicates retakes")
    void testComputeMetricsRules() {
        Subject math = new Subject();
        math.setId(UUID.randomUUID());
        math.setSubjectCode("MATH01");
        math.setCredits(3);
        math.setIsCalculatedInGpa(true);

        Subject pe = new Subject();
        pe.setId(UUID.randomUUID());
        pe.setSubjectCode("PE01");
        pe.setCredits(2);
        pe.setIsCalculatedInGpa(false);

        Subject algo = new Subject();
        algo.setId(UUID.randomUUID());
        algo.setSubjectCode("ALGO01");
        algo.setCredits(4);
        algo.setIsCalculatedInGpa(true);

        // Failed attempt on MATH01 (3.0 -> F), then retake passed with 8.5 -> A (4.0)
        StudentSubjectGrade mathFail = makeGrade(math, "HK1 2024-2025", 3, 3.0, 0.0, "F");
        StudentSubjectGrade mathRetake = makeGrade(math, "HK2 2024-2025", 3, 8.5, 4.0, "A");

        // Passed non-GPA subject (PE01: 2 credits, does NOT enter GPA numerator/denominator)
        StudentSubjectGrade pePass = makeGrade(pe, "HK1 2024-2025", 2, 9.0, 4.0, "A");

        // Failed GPA subject (ALGO01: 4 credits, score 3.5 -> F, does NOT enter passedCredits, DOES enter GPA)
        StudentSubjectGrade algoFail = makeGrade(algo, "HK2 2024-2025", 4, 3.5, 0.0, "F");

        GradeService.AcademicMetrics metrics = gradeService.computeMetrics(
                List.of(mathFail, mathRetake, pePass, algoFail));

        // Passed credits = mathRetake(3) + pePass(2) = 5 (algoFail excluded, mathFail deduplicated)
        assertEquals(5, metrics.getPassedCredits());
        // GPA credits = mathRetake(3) + algoFail(4) = 7 (pePass excluded because isCalculatedInGpa=false)
        assertEquals(7, metrics.getGpaCredits());
        // GPA4 = (4.0*3 + 0.0*4) / 7 = 12 / 7 = 1.71
        assertEquals(1.71, metrics.getGpa4());
        // GPA10 = (8.5*3 + 3.5*4) / 7 = 39.5 / 7 = 5.64
        assertEquals(5.64, metrics.getGpa10());
        assertEquals("Yếu", metrics.getClassification());
    }

    @Test
    @DisplayName("Academic standing classification thresholds")
    void testClassifications() {
        assertEquals("Chưa xếp loại", gradeService.classifyAcademicStanding(4.0, 0));
        assertEquals("Xuất sắc", gradeService.classifyAcademicStanding(3.6, 15));
        assertEquals("Giỏi", gradeService.classifyAcademicStanding(3.2, 15));
        assertEquals("Khá", gradeService.classifyAcademicStanding(2.5, 15));
        assertEquals("Trung bình", gradeService.classifyAcademicStanding(2.0, 15));
        assertEquals("Yếu", gradeService.classifyAcademicStanding(1.99, 15));
    }

    private StudentSubjectGrade makeGrade(Subject subject, String sem, int credits, double s10, double s4, String letter) {
        StudentSubjectGrade g = new StudentSubjectGrade();
        g.setId(UUID.randomUUID());
        g.setSubject(subject);
        g.setSemester(sem);
        g.setCreditsAtTime(credits);
        g.setScore10(s10);
        g.setScore4(s4);
        g.setGradeLetter(letter);
        return g;
    }
}
