package com.sep.core_service.controller;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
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

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sep.core_service.dto.admin.CreateSurveyWithQuestionsRequest;
import com.sep.core_service.entity.AiRecommendationLog;
import com.sep.core_service.entity.Classroom;
import com.sep.core_service.entity.Survey;
import com.sep.core_service.entity.SurveyAnswer;
import com.sep.core_service.entity.SurveyQuestion;
import com.sep.core_service.entity.SurveyResponse;
import com.sep.core_service.exception.BadRequestException;
import com.sep.core_service.exception.ResourceNotFoundException;
import com.sep.core_service.repository.AiRecommendationLogRepository;
import com.sep.core_service.repository.ClassroomRepository;
import com.sep.core_service.repository.DepartmentRepository;
import com.sep.core_service.repository.SemesterRepository;
import com.sep.core_service.repository.SubjectRepository;
import com.sep.core_service.repository.SurveyAnswerRepository;
import com.sep.core_service.repository.SurveyQuestionRepository;
import com.sep.core_service.repository.SurveyRepository;
import com.sep.core_service.repository.SurveyResponseRepository;
import com.sep.core_service.service.SystemConfigService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/system")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSystemController {

    @Autowired private SurveyRepository surveyRepository;
    @Autowired private SurveyQuestionRepository surveyQuestionRepository;
    @Autowired private SurveyResponseRepository surveyResponseRepository;
    @Autowired private SurveyAnswerRepository surveyAnswerRepository;
    @Autowired private ClassroomRepository classroomRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private SemesterRepository semesterRepository;
    @Autowired private SubjectRepository subjectRepository;
    @Autowired private AiRecommendationLogRepository aiLogRepository;
    @Autowired private SystemConfigService systemConfigService;
    @Autowired private ObjectMapper objectMapper;

    // ==========================================
    // 1. QUẢN LÝ KHẢO SÁT (SURVEYS)
    // ==========================================
    @GetMapping("/surveys")
    public ResponseEntity<List<Map<String, Object>>> getAllSurveys() {
        List<Survey> surveys = surveyRepository.findAllByOrderByCreatedAtDesc();
        List<Map<String, Object>> result = surveys.stream().map(s -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", s.getId());
            map.put("title", s.getTitle());
            map.put("isActive", Boolean.TRUE.equals(s.getIsActive()));
            map.put("createdAt", s.getCreatedAt());
            map.put("classId", s.getCourseClass() != null ? s.getCourseClass().getId() : null);
            map.put("classCode", s.getCourseClass() != null ? s.getCourseClass().getClassCode() : "N/A");
            map.put("subjectName", s.getCourseClass() != null && s.getCourseClass().getSubject() != null
                    ? s.getCourseClass().getSubject().getName() : "N/A");
            map.put("questionCount", surveyQuestionRepository.countBySurveyId(s.getId()));
            map.put("responseCount", surveyResponseRepository.countBySurveyId(s.getId()));
            return map;
        }).collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    @PostMapping("/surveys")
    @Transactional
    public ResponseEntity<Map<String, Object>> createSurveyWithQuestions(
            @Valid @RequestBody CreateSurveyWithQuestionsRequest req) {
        Classroom classroom = classroomRepository.findById(req.getClassId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy Lớp học phần!"));

        Survey survey = new Survey();
        survey.setCourseClass(classroom);
        survey.setTitle(req.getTitle().trim());
        survey.setIsActive(req.getIsActive() != null ? req.getIsActive() : true);
        survey.setCreatedAt(LocalDateTime.now());
        Survey savedSurvey = surveyRepository.save(survey);

        int questionCount = 0;
        if (req.getQuestions() != null) {
            for (CreateSurveyWithQuestionsRequest.QuestionItem item : req.getQuestions()) {
                String qType = item.getQuestionType().trim().toUpperCase();
                if (!qType.equals("RATING") && !qType.equals("MULTIPLE_CHOICE") && !qType.equals("TEXT")) {
                    throw new BadRequestException("Loại câu hỏi không hợp lệ: " + qType);
                }
                SurveyQuestion q = new SurveyQuestion();
                q.setSurvey(savedSurvey);
                q.setQuestionText(item.getQuestionText().trim());
                q.setQuestionType(qType);
                if (item.getOptions() != null && !item.getOptions().isEmpty()) {
                    try {
                        q.setOptionsJson(objectMapper.writeValueAsString(item.getOptions()));
                    } catch (Exception ignored) {}
                }
                surveyQuestionRepository.save(q);
                questionCount++;
            }
        }

        return ResponseEntity.ok(Map.of(
                "id", savedSurvey.getId(),
                "title", savedSurvey.getTitle(),
                "questionCount", questionCount,
                "message", "Đã tạo phiếu khảo sát thành công!"
        ));
    }

    @GetMapping("/surveys/{id}/results")
    public ResponseEntity<Map<String, Object>> getSurveyResults(@PathVariable UUID id) {
        Survey survey = surveyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu khảo sát!"));

        List<SurveyQuestion> questions = surveyQuestionRepository.findBySurveyId(id);
        List<SurveyResponse> responses = surveyResponseRepository.findBySurveyId(id);
        List<UUID> responseIds = responses.stream().map(SurveyResponse::getId).collect(Collectors.toList());
        List<SurveyAnswer> answers = responseIds.isEmpty() ? List.of() : surveyAnswerRepository.findByResponseIdIn(responseIds);

        Map<UUID, List<SurveyAnswer>> answersByQuestion = answers.stream()
                .collect(Collectors.groupingBy(a -> a.getQuestion().getId()));

        List<Map<String, Object>> questionSummaries = questions.stream().map(q -> {
            List<SurveyAnswer> qAnswers = answersByQuestion.getOrDefault(q.getId(), List.of());
            Map<String, Object> qMap = new LinkedHashMap<>();
            qMap.put("id", q.getId());
            qMap.put("questionText", q.getQuestionText());
            qMap.put("questionType", q.getQuestionType());
            qMap.put("totalAnswers", qAnswers.size());

            if ("RATING".equalsIgnoreCase(q.getQuestionType())) {
                double sum = 0;
                int count = 0;
                Map<String, Long> dist = new LinkedHashMap<>();
                for (int r = 1; r <= 5; r++) dist.put(String.valueOf(r), 0L);
                for (SurveyAnswer a : qAnswers) {
                    try {
                        int val = Integer.parseInt(a.getAnswerText().trim());
                        sum += val;
                        count++;
                        dist.merge(String.valueOf(val), 1L, Long::sum);
                    } catch (Exception ignored) {}
                }
                qMap.put("averageRating", count > 0 ? Math.round((sum / count) * 100.0) / 100.0 : 0.0);
                qMap.put("distribution", dist);
            } else if ("MULTIPLE_CHOICE".equalsIgnoreCase(q.getQuestionType())) {
                Map<String, Long> dist = qAnswers.stream()
                        .filter(a -> a.getAnswerText() != null)
                        .collect(Collectors.groupingBy(a -> a.getAnswerText().trim(), Collectors.counting()));
                qMap.put("distribution", dist);
            } else {
                qMap.put("textAnswers", qAnswers.stream()
                        .map(SurveyAnswer::getAnswerText)
                        .filter(t -> t != null && !t.isBlank())
                        .collect(Collectors.toList()));
            }
            return qMap;
        }).collect(Collectors.toList());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", survey.getId());
        res.put("title", survey.getTitle());
        res.put("classCode", survey.getCourseClass().getClassCode());
        res.put("subjectName", survey.getCourseClass().getSubject().getName());
        res.put("totalResponses", responses.size());
        res.put("questions", questionSummaries);
        return ResponseEntity.ok(res);
    }

    @PutMapping("/surveys/{id}/toggle")
    public ResponseEntity<Map<String, Object>> toggleSurvey(@PathVariable UUID id) {
        Survey survey = surveyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khảo sát!"));
        boolean next = !Boolean.TRUE.equals(survey.getIsActive());
        survey.setIsActive(next);
        surveyRepository.save(survey);
        return ResponseEntity.ok(Map.of(
                "id", survey.getId(),
                "isActive", next,
                "message", next ? "Đã mở phiếu khảo sát!" : "Đã đóng phiếu khảo sát!"
        ));
    }

    @DeleteMapping("/surveys/{id}")
    @Transactional
    public ResponseEntity<Map<String, String>> deleteSurvey(@PathVariable UUID id) {
        if (!surveyRepository.existsById(id)) {
            throw new ResourceNotFoundException("Không tìm thấy khảo sát!");
        }
        List<SurveyResponse> responses = surveyResponseRepository.findBySurveyId(id);
        if (!responses.isEmpty()) {
            List<UUID> respIds = responses.stream().map(SurveyResponse::getId).collect(Collectors.toList());
            surveyAnswerRepository.deleteByResponseIdIn(respIds);
            surveyResponseRepository.deleteBySurveyId(id);
        }
        surveyQuestionRepository.deleteBySurveyId(id);
        surveyRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Đã xóa khảo sát thành công!"));
    }

    // ==========================================
    // 2. QUẢN LÝ LOG AI, CẤU HÌNH HỆ THỐNG & BACKUP
    // ==========================================
    @GetMapping("/ai-logs")
    public ResponseEntity<List<Map<String, Object>>> getAiLogs() {
        List<AiRecommendationLog> logs = aiLogRepository.findAllByOrderByGeneratedAtDesc();
        List<Map<String, Object>> result = logs.stream().map(log -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", log.getId());
            map.put("generatedAt", log.getGeneratedAt());
            map.put("recommendationType", log.getRecommendationType());
            map.put("suggestedContent", log.getSuggestedContent());
            map.put("isAcceptedByStudent", Boolean.TRUE.equals(log.getIsAcceptedByStudent()));
            if (log.getStudent() != null) {
                map.put("studentCode", log.getStudent().getStudentCode());
                map.put("studentName", log.getStudent().getUser() != null ? log.getStudent().getUser().getFullName() : "N/A");
            }
            return map;
        }).collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    @GetMapping("/configs")
    public ResponseEntity<Map<String, Boolean>> getSystemConfigs() {
        return ResponseEntity.ok(systemConfigService.getAllSwitches());
    }

    @PutMapping("/configs")
    public ResponseEntity<Map<String, Boolean>> updateSystemConfigs(@RequestBody Map<String, Boolean> updates) {
        return ResponseEntity.ok(systemConfigService.updateSwitches(updates));
    }

    @GetMapping("/backup")
    public ResponseEntity<byte[]> exportSystemBackup() {
        try {
            Map<String, Object> snapshot = new LinkedHashMap<>();
            snapshot.put("exportedAt", LocalDateTime.now().toString());
            snapshot.put("platform", "Smart Education Platform (SEP)");
            snapshot.put("systemConfigs", systemConfigService.getAllSwitches());
            snapshot.put("departments", departmentRepository.findAll());
            snapshot.put("semesters", semesterRepository.findAll());
            snapshot.put("subjectCount", subjectRepository.count());
            snapshot.put("classroomCount", classroomRepository.count());
            snapshot.put("surveys", surveyRepository.findAll().stream().map(s -> Map.of(
                    "id", s.getId(), "title", s.getTitle(), "isActive", Boolean.TRUE.equals(s.getIsActive())
            )).collect(Collectors.toList()));

            byte[] jsonBytes = objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValueAsString(snapshot)
                    .getBytes(StandardCharsets.UTF_8);

            String filename = "sep_backup_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".json";
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(jsonBytes);
        } catch (Exception e) {
            throw new BadRequestException("Lỗi tạo bản sao lưu hệ thống: " + e.getMessage());
        }
    }
}
