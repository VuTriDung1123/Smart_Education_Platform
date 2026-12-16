package com.sep.core_service;

import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sep.core_service.entity.AttendanceSession;
import com.sep.core_service.entity.Semester;
import com.sep.core_service.entity.User;
import com.sep.core_service.repository.AiRecommendationLogRepository;
import com.sep.core_service.repository.AttendanceSessionRepository;
import com.sep.core_service.repository.SemesterRepository;
import com.sep.core_service.repository.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AcademicFlowIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private SemesterRepository semesterRepository;
    @Autowired private AttendanceSessionRepository attendanceSessionRepository;
    @Autowired private AiRecommendationLogRepository aiRecommendationLogRepository;

    private String login(String username, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("username", username, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    @DisplayName("Full E2E Academic Lifecycle: Enrollment Rules -> Ownership -> QR/Face AI -> Assignment XSS -> Bulk Grades -> Lock -> Transcript & AI Log")
    void testCompleteAcademicLifecycle() throws Exception {
        // Ensure active semester has registration OPEN for this test
        Semester activeSem = semesterRepository.findByIsActiveTrue().orElseGet(() -> {
            Semester s = new Semester();
            s.setName("HK_TEST_2026");
            s.setIsActive(true);
            s.setIsRegistrationOpen(true);
            return semesterRepository.save(s);
        });
        activeSem.setIsRegistrationOpen(true);
        semesterRepository.save(activeSem);

        String adminToken = login("admin1", "123456");
        String gv01Token = login("gv01", "123456");
        String gv02Token = login("gv02", "123456");
        String sv01Token = login("sv01", "123456");
        String sv02Token = login("sv02", "123456");

        User gv01 = userRepository.findByUsername("gv01").orElseThrow();
        User sv01 = userRepository.findByUsername("sv01").orElseThrow();

        // 1. Admin creates Subject 1 (Base) & Subject 2 (requires Subject 1 as prerequisite) & Subject 3 (for schedule conflict)
        String sub1Id = createSubject(adminToken, "ITTEST101", "Kiểm thử Nền tảng", 3, List.of());
        String sub2Id = createSubject(adminToken, "ITTEST202", "Kiểm thử Nâng cao", 3, List.of(UUID.fromString(sub1Id)));
        String sub3Id = createSubject(adminToken, "ITTEST303", "Môn Trùng Lịch", 2, List.of());

        // 2. Admin creates 3 Classrooms assigned to gv01
        // Note: Use dayOfWeek=7, session=6 to avoid conflicting with any existing enrollments of sv01
        String class1Id = createClassroom(adminToken, "CLS_E2E_01", sub1Id, gv01.getId(), 7, 6, "P.TEST1");
        String class2Id = createClassroom(adminToken, "CLS_E2E_02", sub2Id, gv01.getId(), 7, 5, "P.TEST2");
        String classConflictId = createClassroom(adminToken, "CLS_E2E_03", sub3Id, gv01.getId(), 7, 6, "P.TEST3");

        // 3. Student sv01 tries to enroll in class2 BEFORE passing prerequisite sub1 -> 400 Bad Request
        mockMvc.perform(post("/api/students/registration/enroll/" + class2Id)
                        .header("Authorization", "Bearer " + sv01Token))
                .andExpect(status().isBadRequest());

        // 4. Student sv01 enrolls in class1 -> 200 OK
        mockMvc.perform(post("/api/students/registration/enroll/" + class1Id)
                        .header("Authorization", "Bearer " + sv01Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").isNotEmpty());

        // Also enroll sv02 into class1 for expired-QR test
        mockMvc.perform(post("/api/students/registration/enroll/" + class1Id)
                        .header("Authorization", "Bearer " + sv02Token))
                .andExpect(status().isOk());

        // 5. Student sv01 tries to enroll in classConflictId at exact same day/session (7/6) -> 409 Conflict
        mockMvc.perform(post("/api/students/registration/enroll/" + classConflictId)
                        .header("Authorization", "Bearer " + sv01Token))
                .andExpect(status().isConflict());

        // 6. Lecturer ownership check: gv02 cannot view gv01's class students -> 403 Forbidden
        mockMvc.perform(get("/api/lecturer/classes/" + class1Id + "/students")
                        .header("Authorization", "Bearer " + gv02Token))
                .andExpect(status().isForbidden());

        // 7. Lecturer gv01 generates QR attendance -> ZXing data URI returned
        MvcResult qrRes = mockMvc.perform(post("/api/lecturer/advanced/classes/" + class1Id + "/qr-attendance")
                        .header("Authorization", "Bearer " + gv01Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.qrUrl", startsWith("data:image/png;base64,")))
                .andExpect(jsonPath("$.qrData", startsWith("SEP_ATTENDANCE_")))
                .andReturn();
        JsonNode qrJson = objectMapper.readTree(qrRes.getResponse().getContentAsString());
        String qrData = qrJson.get("qrData").asText();
        UUID qrSessionId = UUID.fromString(qrJson.get("sessionId").asText());

        // 8. Student sv01 scans valid QR -> 200 OK (PRESENT)
        mockMvc.perform(post("/api/students/actions/attendance/scan")
                        .header("Authorization", "Bearer " + sv01Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("qrData", qrData))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PRESENT"));

        // 9. Duplicate QR scan by sv01 -> 409 Conflict
        mockMvc.perform(post("/api/students/actions/attendance/scan")
                        .header("Authorization", "Bearer " + sv01Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("qrData", qrData))))
                .andExpect(status().isConflict());

        // 10. Expire the QR session -> sv02 scan rejected with 400 Bad Request
        AttendanceSession qrSession = attendanceSessionRepository.findById(qrSessionId).orElseThrow();
        qrSession.setExpiresAt(LocalDateTime.now().minusSeconds(10));
        attendanceSessionRepository.saveAndFlush(qrSession);

        mockMvc.perform(post("/api/students/actions/attendance/scan")
                        .header("Authorization", "Bearer " + sv02Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("qrData", qrData))))
                .andExpect(status().isBadRequest());

        // 11. Face AI Attendance: invalid short vector rejected -> 8-dim vector registered -> mismatch rejected -> match saves PRESENT & faceVerified=true
        mockMvc.perform(post("/api/attendance/register-face")
                        .header("Authorization", "Bearer " + sv01Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[0.9, 0.1, 0.2, 0.8]"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/attendance/register-face")
                        .header("Authorization", "Bearer " + sv01Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[0.9, 0.1, 0.2, 0.8, 0.5, 0.3, 0.7, 0.4]"))
                .andExpect(status().isOk());

        MvcResult faceSessionRes = mockMvc.perform(post("/api/attendance/sessions/create")
                        .param("classId", class1Id)
                        .param("requireFace", "true")
                        .header("Authorization", "Bearer " + gv01Token))
                .andExpect(status().isOk())
                .andReturn();
        String faceSessionId = objectMapper.readTree(faceSessionRes.getResponse().getContentAsString()).get("id").asText();

        // Opposite vector -> low cosine similarity -> 400 Bad Request
        mockMvc.perform(post("/api/attendance/check-in")
                        .header("Authorization", "Bearer " + sv01Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "sessionId", faceSessionId,
                                "liveFaceVector", List.of(-0.9, -0.1, -0.2, -0.8, -0.5, -0.3, -0.7, -0.4)))))
                .andExpect(status().isBadRequest());

        // Matching vector -> 200 OK, status = PRESENT, faceVerified = true
        mockMvc.perform(post("/api/attendance/check-in")
                        .header("Authorization", "Bearer " + sv01Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "sessionId", faceSessionId,
                                "liveFaceVector", List.of(0.88, 0.12, 0.21, 0.79, 0.49, 0.31, 0.68, 0.42)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PRESENT"))
                .andExpect(jsonPath("$.faceVerified").value(true));

        // 12. Assignments: XSS blocked, safe URL accepted + versioning + lecturer grading
        MvcResult assignRes = mockMvc.perform(post("/api/lecturer/classes/" + class1Id + "/assignments")
                        .header("Authorization", "Bearer " + gv01Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Lab 01 E2E",
                                "description", "Nộp link GitHub",
                                "deadline", LocalDateTime.now().plusDays(3).toString()))))
                .andExpect(status().isOk())
                .andReturn();
        String assignmentId = objectMapper.readTree(assignRes.getResponse().getContentAsString()).get("id").asText();

        // XSS URL blocked (400)
        mockMvc.perform(post("/api/students/actions/assignments/" + assignmentId + "/submit")
                        .header("Authorization", "Bearer " + sv01Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("fileUrl", "javascript:alert('xss')"))))
                .andExpect(status().isBadRequest());

        // Valid URL submission -> version 1, ON_TIME
        mockMvc.perform(post("/api/students/actions/assignments/" + assignmentId + "/submit")
                        .header("Authorization", "Bearer " + sv01Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("fileUrl", "https://github.com/sep/lab1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ON_TIME"))
                .andExpect(jsonPath("$.version").value(1));

        // Resubmission -> version 2
        mockMvc.perform(post("/api/students/actions/assignments/" + assignmentId + "/submit")
                        .header("Authorization", "Bearer " + sv01Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("fileUrl", "https://github.com/sep/lab1-v2"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(2));

        // Lecturer fetches submissions & grades sv01's submission
        MvcResult subsRes = mockMvc.perform(get("/api/lecturer/assignments/" + assignmentId + "/submissions")
                        .header("Authorization", "Bearer " + gv01Token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode submissionsArr = objectMapper.readTree(subsRes.getResponse().getContentAsString()).get("submissions");
        String sv01SubmissionId = null;
        for (JsonNode s : submissionsArr) {
            if (sv01.getId().toString().equals(s.get("studentId").asText())) {
                sv01SubmissionId = s.get("submissionId").asText();
            }
        }
        assertTrue(sv01SubmissionId != null && !sv01SubmissionId.isBlank());

        mockMvc.perform(put("/api/lecturer/submissions/" + sv01SubmissionId + "/grade")
                        .header("Authorization", "Bearer " + gv01Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("score", 9.0, "feedback", "Làm bài rất tốt!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(9.0));

        // 13. Bulk grades -> Real Excel Export -> Lock Grades -> Syncs Transcript & Unlocks Prerequisite
        mockMvc.perform(post("/api/lecturer/classes/" + class1Id + "/grades/bulk")
                        .header("Authorization", "Bearer " + gv01Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(List.of(Map.of(
                                "studentId", sv01.getId().toString(),
                                "processScore", 8.0,
                                "finalScore", 9.0)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updatedCount").value(1));

        // Verify Excel export returns valid .xlsx workbook with real enrolled students (>= 2 data rows)
        byte[] xlsxBytes = mockMvc.perform(get("/api/lecturer/actions/classes/" + class1Id + "/export-grades")
                        .header("Authorization", "Bearer " + gv01Token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(xlsxBytes))) {
            assertEquals("BangDiem", wb.getSheetName(0));
            assertTrue(wb.getSheetAt(0).getLastRowNum() >= 2);
        }

        // Lock grades -> syncs GradeScore (8.0*0.4 + 9.0*0.6 = 8.6 -> A / 4.0) to StudentSubjectGrade + AcademicSummary
        mockMvc.perform(put("/api/lecturer/actions/classes/" + class1Id + "/lock")
                        .header("Authorization", "Bearer " + gv01Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.locked").value(true))
                .andExpect(jsonPath("$.finalizedCount").value(1))
                .andExpect(jsonPath("$.passedCount").value(1));

        // Editing grades after lock is blocked (400)
        mockMvc.perform(post("/api/lecturer/classes/" + class1Id + "/grades/bulk")
                        .header("Authorization", "Bearer " + gv01Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(List.of(Map.of(
                                "studentId", sv01.getId().toString(),
                                "processScore", 5.0,
                                "finalScore", 5.0)))))
                .andExpect(status().isBadRequest());

        // Student Transcript now immediately shows ITTEST101 with 8.6 / 4.0 / A
        MvcResult transcriptRes = mockMvc.perform(get("/api/grades/transcript/me")
                        .header("Authorization", "Bearer " + sv01Token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode transcriptJson = objectMapper.readTree(transcriptRes.getResponse().getContentAsString());
        boolean foundSubjectInTranscript = false;
        for (JsonNode row : transcriptJson.get("bang_diem_chi_tiet")) {
            if ("ITTEST101".equals(row.get("ma_mon").asText())) {
                foundSubjectInTranscript = true;
                assertEquals(8.6, row.get("diem_he_10").asDouble(), 0.01);
                assertEquals(4.0, row.get("diem_he_4").asDouble(), 0.01);
                assertEquals("A", row.get("diem_chu").asText());
                assertTrue(row.get("dat").asBoolean());
            }
        }
        assertTrue(foundSubjectInTranscript, "Locked class grade must sync immediately to Transcript!");

        // AI Advisor persists an AiRecommendationLog record
        long logsBefore = aiRecommendationLogRepository.count();
        mockMvc.perform(get("/api/students/registration/ai-recommendations")
                        .header("Authorization", "Bearer " + sv01Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recommendations").isArray());
        assertTrue(aiRecommendationLogRepository.count() > logsBefore, "AI Advisor must persist recommendation log!");

        // Because sv01 passed ITTEST101, prerequisite for ITTEST202 (class2Id) is now satisfied -> enroll succeeds!
        mockMvc.perform(post("/api/students/registration/enroll/" + class2Id)
                        .header("Authorization", "Bearer " + sv01Token))
                .andExpect(status().isOk());
    }

    private String createSubject(String adminToken, String code, String name, int credits, List<UUID> prereqIds) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/subjects")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "subjectCode", code,
                                "name", name,
                                "credits", credits,
                                "isCalculatedInGpa", true,
                                "isElective", false,
                                "category", "Chuyên ngành",
                                "prerequisiteSubjectIds", prereqIds))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asText();
    }

    private String createClassroom(String adminToken, String classCode, String subjectId, UUID lecturerId, int dayOfWeek, int session, String room) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/classrooms")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "classCode", classCode,
                                "subjectId", subjectId,
                                "lecturerId", lecturerId.toString(),
                                "semester", "HK1",
                                "academicYear", "2025-2026",
                                "status", "OPEN",
                                "maxCapacity", 40,
                                "dayOfWeek", dayOfWeek,
                                "session", session,
                                "room", room))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asText();
    }
}
