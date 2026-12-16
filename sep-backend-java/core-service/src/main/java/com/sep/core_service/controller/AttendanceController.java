package com.sep.core_service.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sep.core_service.dto.lecturer.FaceCheckInRequest;
import com.sep.core_service.entity.AttendanceRecord;
import com.sep.core_service.entity.AttendanceSession;
import com.sep.core_service.entity.Classroom;
import com.sep.core_service.entity.Student;
import com.sep.core_service.entity.User;
import com.sep.core_service.exception.BadRequestException;
import com.sep.core_service.exception.ConflictException;
import com.sep.core_service.exception.ForbiddenException;
import com.sep.core_service.exception.ResourceNotFoundException;
import com.sep.core_service.repository.AttendanceRecordRepository;
import com.sep.core_service.repository.AttendanceSessionRepository;
import com.sep.core_service.repository.EnrollmentRepository;
import com.sep.core_service.repository.UserRepository;
import com.sep.core_service.security.SecurityUtils;
import com.sep.core_service.service.ClassroomOwnershipService;
import com.sep.core_service.service.IdentityProfileService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

    private static final double FACE_SIMILARITY_THRESHOLD = 0.75;

    @Autowired private UserRepository userRepository;
    @Autowired private AttendanceSessionRepository sessionRepository;
    @Autowired private AttendanceRecordRepository recordRepository;
    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private ClassroomOwnershipService ownershipService;
    @Autowired private IdentityProfileService identityProfileService;
    @Autowired private ObjectMapper objectMapper;

    @PostMapping("/register-face")
    @Transactional
    public ResponseEntity<Map<String, Object>> registerFaceForSelf(@RequestBody List<Double> faceVector) {
        return saveFaceVector(SecurityUtils.currentUserId(), faceVector);
    }

    @PostMapping("/register-face/{userId}")
    @Transactional
    public ResponseEntity<Map<String, Object>> registerFace(
            @PathVariable UUID userId,
            @RequestBody String faceVectorJson) {
        if (!SecurityUtils.isAdmin() && !SecurityUtils.currentUserId().equals(userId)) {
            throw new ForbiddenException("Bạn không có quyền đăng ký khuôn mặt cho người dùng khác!");
        }
        List<Double> parsed = parseAndValidateVector(faceVectorJson);
        return saveFaceVector(userId, parsed);
    }

    private ResponseEntity<Map<String, Object>> saveFaceVector(UUID userId, List<Double> vector) {
        validateVector(vector);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy User!"));
        try {
            user.setFaceVector(objectMapper.writeValueAsString(vector));
            userRepository.save(user);
        } catch (Exception e) {
            throw new BadRequestException("Không thể lưu dữ liệu vector khuôn mặt!");
        }
        return ResponseEntity.ok(Map.of(
                "message", "Đã cập nhật dữ liệu khuôn mặt cho " + user.getFullName() + " thành công!",
                "dimensions", vector.size()
        ));
    }

    @PostMapping("/sessions/create")
    @PreAuthorize("hasAnyRole('LECTURER', 'ADMIN')")
    @Transactional
    public ResponseEntity<Map<String, Object>> createSession(
            @RequestParam UUID classId,
            @RequestParam(defaultValue = "false") boolean requireFace,
            @RequestParam(defaultValue = "300") int durationSeconds) {
        Classroom classroom = ownershipService.getClassroomAndVerifyLecturer(classId);

        int safeDuration = Math.max(60, Math.min(durationSeconds, 3600));
        AttendanceSession session = new AttendanceSession();
        session.setCourseClass(classroom);
        session.setSessionDate(LocalDate.now());
        session.setIsFaceRequired(requireFace);
        session.setExpiresAt(LocalDateTime.now().plusSeconds(safeDuration));
        session.setQrToken(UUID.randomUUID().toString().replace("-", "").substring(0, 16));
        session = sessionRepository.save(session);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", session.getId());
        res.put("classId", classroom.getId());
        res.put("classCode", classroom.getClassCode());
        res.put("sessionDate", session.getSessionDate());
        res.put("isFaceRequired", session.getIsFaceRequired());
        res.put("expiresAt", session.getExpiresAt());
        return ResponseEntity.ok(res);
    }

    @PostMapping("/check-in")
    @Transactional
    public ResponseEntity<Map<String, Object>> checkInWithFace(@Valid @RequestBody FaceCheckInRequest req) {
        UUID studentUserId = SecurityUtils.currentUserId();
        return performCheckIn(req.getSessionId(), studentUserId, req.getLiveFaceVector());
    }

    private ResponseEntity<Map<String, Object>> performCheckIn(UUID sessionId, UUID studentUserId, List<Double> liveVector) {
        AttendanceSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Phiên điểm danh không hợp lệ!"));

        if (session.getExpiresAt() != null && LocalDateTime.now().isAfter(session.getExpiresAt())) {
            throw new BadRequestException("Phiên điểm danh đã hết hạn!");
        }

        Student student = identityProfileService.getOrCreateStudentByUserId(studentUserId);

        boolean isEnrolled = enrollmentRepository.existsByStudentIdAndCourseClassIdAndStatus(
                student.getId(), session.getCourseClass().getId(), "ENROLLED");
        if (!isEnrolled) {
            throw new ForbiddenException("Bạn chưa đăng ký lớp học phần này nên không thể điểm danh!");
        }

        if (recordRepository.existsBySessionIdAndStudentId(sessionId, student.getId())) {
            throw new ConflictException("Bạn đã điểm danh cho buổi học này rồi!");
        }

        boolean faceVerified = false;
        Double similarity = null;

        if (Boolean.TRUE.equals(session.getIsFaceRequired())) {
            String storedJson = student.getUser().getFaceVector();
            if (storedJson == null || storedJson.isBlank()) {
                throw new BadRequestException("Bạn chưa đăng ký dữ liệu khuôn mặt trong hồ sơ cá nhân!");
            }
            if (liveVector == null || liveVector.isEmpty()) {
                throw new BadRequestException("Buổi điểm danh này yêu cầu xác thực khuôn mặt AI!");
            }
            List<Double> storedVector = parseAndValidateVector(storedJson);
            validateVector(liveVector);
            if (storedVector.size() != liveVector.size()) {
                throw new BadRequestException("Kích thước vector khuôn mặt không khớp với dữ liệu đã đăng ký!");
            }
            similarity = computeCosineSimilarity(storedVector, liveVector);
            if (similarity < FACE_SIMILARITY_THRESHOLD) {
                throw new BadRequestException(String.format(
                        "Xác thực khuôn mặt không khớp (độ tương đồng %.1f%% < ngưỡng %.0f%%)!",
                        similarity * 100.0, FACE_SIMILARITY_THRESHOLD * 100.0));
            }
            faceVerified = true;
        }

        AttendanceRecord record = new AttendanceRecord();
        record.setSession(session);
        record.setStudent(student);
        record.setFaceVerified(faceVerified);
        record.setStatus("PRESENT");
        record = recordRepository.save(record);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", record.getId());
        res.put("sessionId", sessionId);
        res.put("status", record.getStatus());
        res.put("faceVerified", record.getFaceVerified());
        if (similarity != null) {
            res.put("similarity", Math.round(similarity * 1000.0) / 10.0);
        }
        res.put("message", faceVerified
                ? "Điểm danh xác thực khuôn mặt AI thành công!"
                : "Điểm danh thành công!");
        return ResponseEntity.ok(res);
    }

    private List<Double> parseAndValidateVector(String rawJson) {
        try {
            List<Double> list = objectMapper.readValue(rawJson, new TypeReference<List<Double>>() {});
            validateVector(list);
            return list;
        } catch (BadRequestException e) {
            throw e;
        } catch (Exception e) {
            throw new BadRequestException("Dữ liệu faceVector phải là mảng JSON các số thực hợp lệ!");
        }
    }

    private void validateVector(List<Double> vector) {
        if (vector == null || vector.size() < 8 || vector.size() > 2048) {
            throw new BadRequestException("Vector khuôn mặt phải có từ 8 đến 2048 giá trị số!");
        }
        double normSq = 0.0;
        for (Double v : vector) {
            if (v == null || Double.isNaN(v) || Double.isInfinite(v)) {
                throw new BadRequestException("Vector khuôn mặt chứa giá trị không hợp lệ!");
            }
            normSq += v * v;
        }
        if (normSq == 0.0) {
            throw new BadRequestException("Vector khuôn mặt không hợp lệ (vector 0)!");
        }
    }

    private double computeCosineSimilarity(List<Double> a, List<Double> b) {
        double dot = 0.0, normA = 0.0, normB = 0.0;
        for (int i = 0; i < a.size(); i++) {
            double va = a.get(i);
            double vb = b.get(i);
            dot += va * vb;
            normA += va * va;
            normB += vb * vb;
        }
        double denom = Math.sqrt(normA) * Math.sqrt(normB);
        return denom == 0.0 ? 0.0 : dot / denom;
    }
}
