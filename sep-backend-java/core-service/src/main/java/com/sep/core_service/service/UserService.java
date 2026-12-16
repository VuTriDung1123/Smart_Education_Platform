package com.sep.core_service.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.sep.core_service.dto.admin.CreateUserRequest;
import com.sep.core_service.dto.admin.RegisterRequest;
import com.sep.core_service.dto.admin.UpdateUserRequest;
import com.sep.core_service.dto.admin.UserResponse;
import com.sep.core_service.entity.Lecturer;
import com.sep.core_service.entity.Role;
import com.sep.core_service.entity.User;
import com.sep.core_service.exception.BadRequestException;
import com.sep.core_service.exception.ConflictException;
import com.sep.core_service.exception.ResourceNotFoundException;
import com.sep.core_service.repository.AnnouncementRepository;
import com.sep.core_service.repository.ClassroomRepository;
import com.sep.core_service.repository.EnrollmentRepository;
import com.sep.core_service.repository.LecturerRepository;
import com.sep.core_service.repository.RoleRepository;
import com.sep.core_service.repository.StudentRepository;
import com.sep.core_service.repository.StudentSubjectGradeRepository;
import com.sep.core_service.repository.UserRepository;

@Service
public class UserService {

    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private LecturerRepository lecturerRepository;
    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private StudentSubjectGradeRepository studentSubjectGradeRepository;
    @Autowired private ClassroomRepository classroomRepository;
    @Autowired private AnnouncementRepository announcementRepository;
    @Autowired private IdentityProfileService identityProfileService;
    @Autowired private PasswordEncoder passwordEncoder;

    @Transactional
    public UserResponse registerStudent(RegisterRequest req) {
        String username = req.getUsername().trim();
        String email = req.getEmail().trim().toLowerCase();

        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("Tên đăng nhập đã tồn tại!");
        }
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email đã được sử dụng!");
        }
        if (req.getStudentCode() != null && !req.getStudentCode().isBlank()
                && studentRepository.existsByStudentCode(req.getStudentCode().trim())) {
            throw new ConflictException("Mã sinh viên đã tồn tại!");
        }

        Role studentRole = roleRepository.findByName("STUDENT")
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vai trò STUDENT trong hệ thống!"));

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setFullName(req.getFullName().trim());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setStatus("ACTIVE");
        user.setTokenVersion(0);
        user.setCreatedAt(LocalDateTime.now());
        if (req.getStudentCode() != null && !req.getStudentCode().isBlank()) {
            user.setStudentCode(req.getStudentCode().trim());
        }
        user.setRoles(new HashSet<>(Set.of(studentRole)));

        User saved = userRepository.save(user);
        identityProfileService.getOrCreateStudent(saved);
        return toUserResponse(saved, null);
    }

    public List<UserResponse> getAllUsers() {
        List<User> users = userRepository.findAll();
        Map<UUID, Lecturer> lecturerMap = lecturerRepository.findAll().stream()
                .collect(Collectors.toMap(Lecturer::getId, l -> l, (a, b) -> a));

        return users.stream()
                .map(u -> toUserResponse(u, lecturerMap.get(u.getId())))
                .collect(Collectors.toList());
    }

    @Transactional
    public UserResponse createUserByAdmin(CreateUserRequest req) {
        String username = req.getUsername().trim();
        String email = req.getEmail().trim().toLowerCase();
        String roleName = req.getRole().trim().toUpperCase();

        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("Tên đăng nhập '" + username + "' đã tồn tại!");
        }
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email '" + email + "' đã được sử dụng!");
        }

        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new BadRequestException("Không tìm thấy vai trò: " + roleName));

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setFullName(req.getFullName().trim());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setStatus("ACTIVE");
        user.setTokenVersion(0);
        user.setCreatedAt(LocalDateTime.now());
        user.setPhone(req.getPhone());
        if ("STUDENT".equals(roleName)) {
            user.setStudentCode(req.getStudentCode() != null && !req.getStudentCode().isBlank() ? req.getStudentCode().trim() : null);
            user.setMajor(req.getMajor());
            user.setBatch(req.getBatch());
        }
        user.setRoles(new HashSet<>(Set.of(role)));

        User saved = userRepository.save(user);
        identityProfileService.ensureProfileForRole(
                saved, roleName, req.getStudentCode(), req.getLecturerCode(), req.getDepartmentId(), req.getDegree());

        Lecturer lecturer = lecturerRepository.findById(saved.getId()).orElse(null);
        return toUserResponse(saved, lecturer);
    }

    @Transactional
    public UserResponse updateUser(UUID id, UpdateUserRequest req) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản!"));

        String newEmail = req.getEmail().trim().toLowerCase();
        userRepository.findByEmail(newEmail).ifPresent(other -> {
            if (!other.getId().equals(id)) {
                throw new ConflictException("Email '" + newEmail + "' đã được sử dụng bởi tài khoản khác!");
            }
        });

        user.setFullName(req.getFullName().trim());
        user.setEmail(newEmail);
        if (req.getPhone() != null) {
            user.setPhone(req.getPhone().trim());
        }

        String previousStatus = user.getStatus();
        if (req.getStatus() != null && !req.getStatus().isBlank()) {
            String normalizedStatus = req.getStatus().trim().toUpperCase();
            if (!normalizedStatus.equals("ACTIVE") && !normalizedStatus.equals("INACTIVE")) {
                throw new BadRequestException("Trạng thái tài khoản chỉ chấp nhận ACTIVE hoặc INACTIVE!");
            }
            user.setStatus(normalizedStatus);
            // Revoke active JWT immediately when locking account
            if ("INACTIVE".equals(normalizedStatus) && !"INACTIVE".equalsIgnoreCase(previousStatus)) {
                user.setTokenVersion((user.getTokenVersion() != null ? user.getTokenVersion() : 0) + 1);
            }
        }

        String assignedRole = null;
        if (req.getRole() != null && !req.getRole().isBlank()) {
            final String targetRole = req.getRole().trim().toUpperCase();
            assignedRole = targetRole;
            Role role = roleRepository.findByName(targetRole)
                    .orElseThrow(() -> new BadRequestException("Không tìm thấy vai trò: " + targetRole));
            user.setRoles(new HashSet<>(Set.of(role)));
        }

        if (req.getStudentCode() != null && !req.getStudentCode().isBlank()) {
            String code = req.getStudentCode().trim();
            studentRepository.findByStudentCode(code).ifPresent(other -> {
                if (!other.getId().equals(id)) {
                    throw new ConflictException("Mã sinh viên '" + code + "' đã tồn tại!");
                }
            });
            user.setStudentCode(code);
            studentRepository.findById(id).ifPresent(s -> {
                s.setStudentCode(code);
                studentRepository.save(s);
            });
        }

        User saved = userRepository.save(user);

        if (assignedRole != null) {
            identityProfileService.ensureProfileForRole(
                    saved, assignedRole, req.getStudentCode(), req.getLecturerCode(), req.getDepartmentId(), req.getDegree());
        } else if (lecturerRepository.existsById(id) && (req.getDepartmentId() != null || req.getDegree() != null || req.getLecturerCode() != null)) {
            identityProfileService.getOrCreateLecturer(saved, req.getDepartmentId(), req.getDegree(), req.getLecturerCode());
        }

        Lecturer lecturer = lecturerRepository.findById(saved.getId()).orElse(null);
        return toUserResponse(saved, lecturer);
    }

    @Transactional
    public void resetPassword(UUID id, String newPassword) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản!"));
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setTokenVersion((user.getTokenVersion() != null ? user.getTokenVersion() : 0) + 1);
        userRepository.save(user);
    }

    @Transactional
    public void deleteUser(UUID targetId, UUID actingAdminId) {
        if (targetId.equals(actingAdminId)) {
            throw new BadRequestException("Bạn không thể tự xóa tài khoản đang đăng nhập của chính mình!");
        }
        User user = userRepository.findById(targetId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản!"));

        if (classroomRepository.existsByLecturerId(targetId)
                || enrollmentRepository.countByStudentId(targetId) > 0
                || studentSubjectGradeRepository.countByStudentId(targetId) > 0
                || announcementRepository.countBySenderId(targetId) > 0) {
            throw new ConflictException("Không thể xóa tài khoản vì đã có dữ liệu học vụ liên kết (lớp học, đăng ký, điểm số, thông báo). Vui lòng chuyển trạng thái sang 'Khóa tài khoản' (INACTIVE)!");
        }

        studentRepository.findById(targetId).ifPresent(studentRepository::delete);
        lecturerRepository.findById(targetId).ifPresent(lecturerRepository::delete);
        userRepository.delete(user);
    }

    @Transactional
    public Map<String, Object> importUsersFromExcel(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File Excel đang trống!");
        }
        String fileName = file.getOriginalFilename();
        if (fileName == null || !fileName.toLowerCase().endsWith(".xlsx")) {
            throw new BadRequestException("Chỉ hỗ trợ định dạng tệp Excel .xlsx!");
        }

        int importedCount = 0;
        int skippedCount = 0;
        List<String> errors = new ArrayList<>();

        Set<String> seenUsernames = new HashSet<>();
        Set<String> seenEmails = new HashSet<>();
        Map<String, Role> roleCache = new HashMap<>();

        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();
            FormulaEvaluator evaluator = workbook.getCreationHelper().createFormulaEvaluator();

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String username = formatter.formatCellValue(row.getCell(0), evaluator).trim();
                String fullName = formatter.formatCellValue(row.getCell(1), evaluator).trim();
                String email = formatter.formatCellValue(row.getCell(2), evaluator).trim().toLowerCase();
                String rawRole = formatter.formatCellValue(row.getCell(3), evaluator).trim().toUpperCase();
                String optionalCode = row.getCell(4) != null
                        ? formatter.formatCellValue(row.getCell(4), evaluator).trim() : null;

                if (username.isEmpty() && fullName.isEmpty() && email.isEmpty()) {
                    continue;
                }
                if (username.isEmpty()) {
                    skippedCount++;
                    errors.add("Dòng " + (i + 1) + ": Thiếu tên đăng nhập");
                    continue;
                }
                if (email.isEmpty() || !email.contains("@")) {
                    skippedCount++;
                    errors.add("Dòng " + (i + 1) + " (" + username + "): Email không hợp lệ hoặc để trống");
                    continue;
                }
                if (seenUsernames.contains(username.toLowerCase()) || userRepository.existsByUsername(username)) {
                    skippedCount++;
                    errors.add("Dòng " + (i + 1) + " (" + username + "): Trùng tên đăng nhập");
                    continue;
                }
                if (seenEmails.contains(email) || userRepository.existsByEmail(email)) {
                    skippedCount++;
                    errors.add("Dòng " + (i + 1) + " (" + email + "): Trùng địa chỉ email");
                    continue;
                }

                String safeRoleName = ("ADMIN".equals(rawRole) || "LECTURER".equals(rawRole) || "STUDENT".equals(rawRole))
                        ? rawRole : "STUDENT";
                Role role = roleCache.computeIfAbsent(safeRoleName, r -> roleRepository.findByName(r).orElse(null));
                if (role == null) {
                    skippedCount++;
                    errors.add("Dòng " + (i + 1) + ": Không tìm thấy vai trò " + safeRoleName);
                    continue;
                }

                User user = new User();
                user.setUsername(username);
                user.setFullName(fullName.isEmpty() ? username : fullName);
                user.setEmail(email);
                user.setPassword(passwordEncoder.encode("123456"));
                user.setStatus("ACTIVE");
                user.setTokenVersion(0);
                user.setCreatedAt(LocalDateTime.now());
                user.setRoles(new HashSet<>(Set.of(role)));
                if ("STUDENT".equals(safeRoleName) && optionalCode != null && !optionalCode.isBlank()) {
                    user.setStudentCode(optionalCode);
                }

                User saved = userRepository.save(user);
                identityProfileService.ensureProfileForRole(
                        saved, safeRoleName,
                        "STUDENT".equals(safeRoleName) ? optionalCode : null,
                        "LECTURER".equals(safeRoleName) ? optionalCode : null,
                        null, null);

                seenUsernames.add(username.toLowerCase());
                seenEmails.add(email);
                importedCount++;
            }
        } catch (BadRequestException e) {
            throw e;
        } catch (Exception e) {
            throw new BadRequestException("Lỗi khi đọc file Excel: " + e.getMessage());
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("importedCount", importedCount);
        summary.put("skippedCount", skippedCount);
        summary.put("errors", errors);
        summary.put("message", "Đã import thành công " + importedCount + " tài khoản"
                + (skippedCount > 0 ? " (bỏ qua " + skippedCount + " dòng trùng/lỗi)." : "!"));
        return summary;
    }

    public UserResponse toUserResponse(User user, Lecturer lecturer) {
        List<UserResponse.RoleItem> roleItems = user.getRoles() == null ? List.of()
                : user.getRoles().stream()
                    .map(r -> UserResponse.RoleItem.builder().id(r.getId()).name(r.getName()).build())
                    .collect(Collectors.toList());

        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .status(user.getStatus())
                .studentCode(user.getStudentCode())
                .lecturerCode(lecturer != null ? lecturer.getLecturerCode() : null)
                .departmentId(lecturer != null && lecturer.getDepartment() != null ? lecturer.getDepartment().getId() : null)
                .departmentName(lecturer != null && lecturer.getDepartment() != null ? lecturer.getDepartment().getName() : null)
                .degree(lecturer != null ? lecturer.getDegree() : null)
                .major(user.getMajor())
                .batch(user.getBatch())
                .phone(user.getPhone())
                .avatarUrl(user.getAvatarUrl())
                .createdAt(user.getCreatedAt())
                .roles(roleItems)
                .build();
    }
}
