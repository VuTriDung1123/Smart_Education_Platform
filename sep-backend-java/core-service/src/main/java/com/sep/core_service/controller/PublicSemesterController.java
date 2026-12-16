package com.sep.core_service.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sep.core_service.entity.Semester;
import com.sep.core_service.repository.SemesterRepository;

@RestController
@RequestMapping("/api/semesters")
public class PublicSemesterController {

    @Autowired private SemesterRepository semesterRepository;

    @GetMapping("/active")
    public ResponseEntity<Map<String, Object>> getActiveSemester() {
        Semester sem = semesterRepository.findByIsActiveTrue().orElse(null);
        Map<String, Object> result = new LinkedHashMap<>();
        if (sem == null) {
            result.put("id", null);
            result.put("name", "Chưa có học kỳ hoạt động");
            result.put("isActive", false);
            result.put("isRegistrationOpen", false);
            result.put("startDate", null);
            result.put("endDate", null);
        } else {
            result.put("id", sem.getId());
            result.put("name", sem.getName());
            result.put("isActive", Boolean.TRUE.equals(sem.getIsActive()));
            result.put("isRegistrationOpen", Boolean.TRUE.equals(sem.getIsRegistrationOpen()));
            result.put("startDate", sem.getStartDate());
            result.put("endDate", sem.getEndDate());
        }
        return ResponseEntity.ok(result);
    }
}
