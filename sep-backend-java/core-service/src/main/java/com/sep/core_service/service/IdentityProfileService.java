package com.sep.core_service.service;

import java.time.Year;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sep.core_service.entity.Department;
import com.sep.core_service.entity.Lecturer;
import com.sep.core_service.entity.Student;
import com.sep.core_service.entity.User;
import com.sep.core_service.exception.ResourceNotFoundException;
import com.sep.core_service.repository.DepartmentRepository;
import com.sep.core_service.repository.LecturerRepository;
import com.sep.core_service.repository.StudentRepository;
import com.sep.core_service.repository.UserRepository;

@Service
public class IdentityProfileService {

    private static final Pattern YEAR_PATTERN = Pattern.compile("(20\\d{2})");

    @Autowired private UserRepository userRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private LecturerRepository lecturerRepository;
    @Autowired private DepartmentRepository departmentRepository;

    @Transactional
    public synchronized Student getOrCreateStudent(User user) {
        return studentRepository.findById(user.getId()).orElseGet(() -> {
            User managedUser = userRepository.findById(user.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản!"));

            String candidateCode = (managedUser.getStudentCode() != null && !managedUser.getStudentCode().isBlank())
                    ? managedUser.getStudentCode().trim()
                    : generateUniqueStudentCode(managedUser);

            if (studentRepository.existsByStudentCode(candidateCode)) {
                candidateCode = generateUniqueStudentCode(managedUser);
            }

            if (managedUser.getStudentCode() == null || managedUser.getStudentCode().isBlank()) {
                managedUser.setStudentCode(candidateCode);
                userRepository.save(managedUser);
            }

            Student student = new Student();
            student.setUser(managedUser);
            student.setStudentCode(candidateCode);
            student.setEnrollmentYear(parseEnrollmentYear(managedUser.getBatch()));
            student.setAcademicStatus("STUDYING");
            return studentRepository.save(student);
        });
    }

    @Transactional
    public synchronized Student getOrCreateStudentByUserId(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản sinh viên!"));
        return getOrCreateStudent(user);
    }

    @Transactional
    public synchronized Lecturer getOrCreateLecturer(User user, UUID departmentId, String degree, String explicitCode) {
        Lecturer existing = lecturerRepository.findById(user.getId()).orElse(null);
        if (existing != null) {
            boolean changed = false;
            if (departmentId != null) {
                Department dept = departmentRepository.findById(departmentId)
                        .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy Khoa!"));
                existing.setDepartment(dept);
                changed = true;
            }
            if (degree != null && !degree.isBlank()) {
                existing.setDegree(degree.trim());
                changed = true;
            }
            if (explicitCode != null && !explicitCode.isBlank() && !explicitCode.trim().equals(existing.getLecturerCode())) {
                if (!lecturerRepository.existsByLecturerCode(explicitCode.trim())) {
                    existing.setLecturerCode(explicitCode.trim());
                    changed = true;
                }
            }
            return changed ? lecturerRepository.save(existing) : existing;
        }

        User managedUser = userRepository.findById(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản giảng viên!"));

        String code = (explicitCode != null && !explicitCode.isBlank() && !lecturerRepository.existsByLecturerCode(explicitCode.trim()))
                ? explicitCode.trim()
                : generateUniqueLecturerCode(managedUser);

        Lecturer lecturer = new Lecturer();
        lecturer.setUser(managedUser);
        lecturer.setLecturerCode(code);
        lecturer.setDegree((degree != null && !degree.isBlank()) ? degree.trim() : "Thạc sĩ");
        if (departmentId != null) {
            Department dept = departmentRepository.findById(departmentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy Khoa!"));
            lecturer.setDepartment(dept);
        }
        return lecturerRepository.save(lecturer);
    }

    @Transactional
    public void ensureProfileForRole(User user, String roleName, String studentCode, String lecturerCode, UUID departmentId, String degree) {
        if ("STUDENT".equalsIgnoreCase(roleName)) {
            if (studentCode != null && !studentCode.isBlank()) {
                user.setStudentCode(studentCode.trim());
                userRepository.save(user);
            }
            getOrCreateStudent(user);
        } else if ("LECTURER".equalsIgnoreCase(roleName)) {
            getOrCreateLecturer(user, departmentId, degree, lecturerCode);
        }
    }

    public int parseEnrollmentYear(String batch) {
        if (batch != null) {
            Matcher m = YEAR_PATTERN.matcher(batch);
            if (m.find()) {
                try {
                    return Integer.parseInt(m.group(1));
                } catch (NumberFormatException ignored) {}
            }
        }
        return Year.now().getValue();
    }

    private String generateUniqueStudentCode(User user) {
        String base = "SV" + user.getId().toString().replace("-", "").substring(0, 8).toUpperCase();
        if (!studentRepository.existsByStudentCode(base)) {
            return base;
        }
        return "SV" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }

    private String generateUniqueLecturerCode(User user) {
        String prefix = user.getUsername() != null ? user.getUsername().replaceAll("[^A-Za-z0-9]", "").toUpperCase() : "GV";
        if (prefix.length() > 12) prefix = prefix.substring(0, 12);
        String candidate = prefix.startsWith("GV") ? prefix : "GV" + prefix;
        if (candidate.length() <= 20 && !lecturerRepository.existsByLecturerCode(candidate)) {
            return candidate;
        }
        return "GV" + user.getId().toString().replace("-", "").substring(0, 8).toUpperCase();
    }
}
