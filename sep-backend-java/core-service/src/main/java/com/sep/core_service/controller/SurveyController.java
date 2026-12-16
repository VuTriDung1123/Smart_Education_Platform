package com.sep.core_service.controller;

import java.time.LocalDateTime;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sep.core_service.entity.Classroom;
import com.sep.core_service.entity.Enrollment;
import com.sep.core_service.entity.Student;
import com.sep.core_service.entity.Survey;
import com.sep.core_service.entity.SurveyAnswer;
import com.sep.core_service.entity.SurveyQuestion;
import com.sep.core_service.entity.SurveyResponse;
import com.sep.core_service.exception.BadRequestException;
import com.sep.core_service.exception.ConflictException;
import com.sep.core_service.exception.ForbiddenException;
import com.sep.core_service.exception.ResourceNotFoundException;
import com.sep.core_service.repository.ClassroomRepository;
import com.sep.core_service.repository.EnrollmentRepository;
import com.sep.core_service.repository.SurveyAnswerRepository;
import com.sep.core_service.repository.SurveyQuestionRepository;
import com.sep.core_service.repository.SurveyRepository;
import com.sep.core_service.repository.SurveyResponseRepository;
import com.sep.core_service.security.SecurityUtils;
import com.sep.core_service.service.IdentityProfileService;

@RestController
@RequestMapping("/api/surveys")
public class SurveyController {

    @Autowired private SurveyRepository surveyRepository;
    @Autowired private SurveyQuestionRepository questionRepository;
    @Autowired private SurveyResponseRepository responseRepository;
    @Autowired private SurveyAnswerRepository answerRepository;
    @Autowired private ClassroomRepository classRepository;
    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private IdentityProfileService identityProfileService;
    @Autowired private ObjectMapper objectMapper;

    @GetMapping("/my-available")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<List<Map<String, Object>>> getMyAvailableSurveys() {
        Student student = identityProfileService.getOrCreateStudentByUserId(SecurityUtils.currentUserId());
        List<Enrollment> enrolled = enrollmentRepository.findByStudent_User_IdAndStatus(student.getId(), "ENROLLED");
        List<UUID> classIds = enrolled.stream().map(e -> e.getCourseClass().getId()).collect(Collectors.toList());

        if (classIds.isEmpty()) {
            return ResponseEntity.ok(List.of());
        }

        List<Survey> surveys = surveyRepository.findByCourseClassIdInAndIsActiveTrueOrderByCreatedAtDesc(classIds);
        List<UUID> surveyIds = surveys.stream().map(Survey::getId).collect(Collectors.toList());
        Map<UUID, List<SurveyQuestion>> questionsBySurvey = surveyIds.isEmpty() ? Map.of()
                : questionRepository.findBySurveyIdIn(surveyIds).stream()
                    .collect(Collectors.groupingBy(q -> q.getSurvey().getId()));
        Set<UUID> completedSurveyIds = responseRepository.findByStudentId(student.getId()).stream()
                .map(r -> r.getSurvey().getId())
                .collect(Collectors.toSet());

        List<Map<String, Object>> result = surveys.stream().map(s -> {
            List<Map<String, Object>> qDtos = questionsBySurvey.getOrDefault(s.getId(), List.of()).stream().map(q -> {
                Map<String, Object> qm = new LinkedHashMap<>();
                qm.put("id", q.getId());
                qm.put("questionText", q.getQuestionText());
                qm.put("questionType", q.getQuestionType());
                qm.put("options", parseOptions(q.getOptionsJson()));
                return qm;
            }).collect(Collectors.toList());

            Map<String, Object> sm = new LinkedHashMap<>();
            sm.put("id", s.getId());
            sm.put("title", s.getTitle());
            sm.put("classId", s.getCourseClass().getId());
            sm.put("classCode", s.getCourseClass().getClassCode());
            sm.put("subjectName", s.getCourseClass().getSubject().getName());
            sm.put("lecturerName", s.getCourseClass().getLecturer() != null ? s.getCourseClass().getLecturer().getFullName() : "Chưa phân công");
            sm.put("createdAt", s.getCreatedAt());
            sm.put("isCompleted", completedSurveyIds.contains(s.getId()));
            sm.put("questions", qDtos);
            return sm;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }

    @PostMapping("/{surveyId}/submit-full")
    @PreAuthorize("hasRole('STUDENT')")
    @Transactional
    public ResponseEntity<Map<String, Object>> submitFullSurvey(
            @PathVariable UUID surveyId,
            @RequestBody Map<String, Object> payload) {
        Survey survey = surveyRepository.findById(surveyId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu khảo sát!"));
        if (!Boolean.TRUE.equals(survey.getIsActive())) {
            throw new BadRequestException("Phiếu khảo sát này đã đóng!");
        }

        Student student = identityProfileService.getOrCreateStudentByUserId(SecurityUtils.currentUserId());
        boolean isEnrolled = enrollmentRepository.existsByStudentIdAndCourseClassIdAndStatus(
                student.getId(), survey.getCourseClass().getId(), "ENROLLED");
        if (!isEnrolled) {
            throw new ForbiddenException("Bạn không học lớp học phần của khảo sát này!");
        }
        if (responseRepository.existsBySurveyIdAndStudentId(surveyId, student.getId())) {
            throw new ConflictException("Bạn đã hoàn thành khảo sát này trước đó!");
        }

        @SuppressWarnings("unchecked")
        List<Map<String, String>> rawAnswers = (List<Map<String, String>>) payload.get("answers");
        if (rawAnswers == null || rawAnswers.isEmpty()) {
            throw new BadRequestException("Vui lòng trả lời ít nhất một câu hỏi trước khi gửi!");
        }

        Map<UUID, SurveyQuestion> validQuestions = questionRepository.findBySurveyId(surveyId).stream()
                .collect(Collectors.toMap(SurveyQuestion::getId, q -> q));

        SurveyResponse response = new SurveyResponse();
        response.setSurvey(survey);
        response.setStudent(student);
        response.setSubmittedAt(LocalDateTime.now());
        response = responseRepository.save(response);

        int savedAnswers = 0;
        for (Map<String, String> item : rawAnswers) {
            String qIdStr = item.get("questionId");
            String answerText = item.get("answerText");
            if (qIdStr == null) continue;

            UUID qId = UUID.fromString(qIdStr);
            SurveyQuestion question = validQuestions.get(qId);
            if (question == null) {
                throw new BadRequestException("Câu hỏi không thuộc phiếu khảo sát này!");
            }
            if (answerText == null || answerText.isBlank()) continue;

            SurveyAnswer ans = new SurveyAnswer();
            ans.setResponse(response);
            ans.setQuestion(question);
            ans.setAnswerText(answerText.trim());
            answerRepository.save(ans);
            savedAnswers++;
        }

        if (savedAnswers == 0) {
            throw new BadRequestException("Vui lòng điền nội dung trả lời cho câu hỏi khảo sát!");
        }

        return ResponseEntity.ok(Map.of(
                "responseId", response.getId(),
                "savedAnswers", savedAnswers,
                "message", "Cảm ơn bạn đã hoàn thành phiếu khảo sát!"
        ));
    }

    @PostMapping("/create")
    @PreAuthorize("hasAnyRole('ADMIN', 'LECTURER')")
    @Transactional
    public ResponseEntity<Map<String, Object>> createSurvey(
            @RequestParam UUID classId,
            @RequestParam String title) {
        if (title == null || title.isBlank()) {
            throw new BadRequestException("Tiêu đề khảo sát không được để trống!");
        }
        Classroom classroom = classRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy Lớp học!"));

        Survey survey = new Survey();
        survey.setCourseClass(classroom);
        survey.setTitle(title.trim());
        survey.setIsActive(true);
        survey.setCreatedAt(LocalDateTime.now());
        survey = surveyRepository.save(survey);

        return ResponseEntity.ok(Map.of(
                "id", survey.getId(),
                "title", survey.getTitle(),
                "isActive", survey.getIsActive()
        ));
    }

    @PostMapping("/add-question")
    @PreAuthorize("hasAnyRole('ADMIN', 'LECTURER')")
    @Transactional
    public ResponseEntity<Map<String, Object>> addQuestion(
            @RequestParam UUID surveyId,
            @RequestParam String questionText,
            @RequestParam String type) {
        Survey survey = surveyRepository.findById(surveyId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy Phiếu khảo sát!"));

        String qType = type != null ? type.trim().toUpperCase() : "TEXT";
        if (!qType.equals("TEXT") && !qType.equals("MULTIPLE_CHOICE") && !qType.equals("RATING")) {
            throw new BadRequestException("Loại câu hỏi phải là TEXT, MULTIPLE_CHOICE hoặc RATING!");
        }

        SurveyQuestion question = new SurveyQuestion();
        question.setSurvey(survey);
        question.setQuestionText(questionText.trim());
        question.setQuestionType(qType);
        question = questionRepository.save(question);

        return ResponseEntity.ok(Map.of(
                "id", question.getId(),
                "questionText", question.getQuestionText(),
                "questionType", question.getQuestionType()
        ));
    }

    @PostMapping("/start-response")
    @PreAuthorize("hasRole('STUDENT')")
    @Transactional
    public ResponseEntity<Map<String, Object>> startResponse(@RequestParam UUID surveyId) {
        Survey survey = surveyRepository.findById(surveyId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy Phiếu khảo sát!"));
        if (!Boolean.TRUE.equals(survey.getIsActive())) {
            throw new BadRequestException("Phiếu khảo sát này đã đóng!");
        }

        Student student = identityProfileService.getOrCreateStudentByUserId(SecurityUtils.currentUserId());
        if (!enrollmentRepository.existsByStudentIdAndCourseClassIdAndStatus(student.getId(), survey.getCourseClass().getId(), "ENROLLED")) {
            throw new ForbiddenException("Bạn không thuộc lớp học phần của khảo sát này!");
        }
        if (responseRepository.existsBySurveyIdAndStudentId(surveyId, student.getId())) {
            throw new ConflictException("Bạn đã thực hiện khảo sát này rồi!");
        }

        SurveyResponse response = new SurveyResponse();
        response.setSurvey(survey);
        response.setStudent(student);
        response.setSubmittedAt(LocalDateTime.now());
        response = responseRepository.save(response);

        return ResponseEntity.ok(Map.of(
                "id", response.getId(),
                "surveyId", surveyId,
                "submittedAt", response.getSubmittedAt()
        ));
    }

    @PostMapping("/submit-answer")
    @PreAuthorize("hasRole('STUDENT')")
    @Transactional
    public ResponseEntity<Map<String, Object>> submitAnswer(
            @RequestParam UUID responseId,
            @RequestParam UUID questionId,
            @RequestParam String answerText) {
        SurveyResponse response = responseRepository.findById(responseId)
                .orElseThrow(() -> new ResourceNotFoundException("Chưa bắt đầu làm bài khảo sát!"));
        if (!response.getStudent().getId().equals(SecurityUtils.currentUserId())) {
            throw new ForbiddenException("Bạn không có quyền gửi câu trả lời cho phiên khảo sát của người khác!");
        }

        SurveyQuestion question = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Câu hỏi không tồn tại!"));
        if (!question.getSurvey().getId().equals(response.getSurvey().getId())) {
            throw new BadRequestException("Câu hỏi không thuộc phiếu khảo sát này!");
        }

        SurveyAnswer answer = new SurveyAnswer();
        answer.setResponse(response);
        answer.setQuestion(question);
        answer.setAnswerText(answerText);
        answer = answerRepository.save(answer);

        return ResponseEntity.ok(Map.of(
                "id", answer.getId(),
                "questionId", questionId,
                "answerText", answer.getAnswerText()
        ));
    }

    private List<String> parseOptions(String optionsJson) {
        if (optionsJson == null || optionsJson.isBlank()) return List.of();
        try {
            return objectMapper.readValue(optionsJson, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }
}
