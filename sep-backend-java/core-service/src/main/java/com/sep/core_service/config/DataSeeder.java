package com.sep.core_service.config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.sep.core_service.entity.Department;
import com.sep.core_service.entity.GradeComponent;
import com.sep.core_service.entity.Permission;
import com.sep.core_service.entity.Role;
import com.sep.core_service.entity.Semester;
import com.sep.core_service.entity.Subject;
import com.sep.core_service.entity.User;
import com.sep.core_service.repository.DepartmentRepository;
import com.sep.core_service.repository.GradeComponentRepository;
import com.sep.core_service.repository.PermissionRepository;
import com.sep.core_service.repository.RoleRepository;
import com.sep.core_service.repository.SemesterRepository;
import com.sep.core_service.repository.SubjectRepository;
import com.sep.core_service.repository.UserRepository;
import com.sep.core_service.service.IdentityProfileService;
import com.sep.core_service.service.SystemConfigService;

@Component
public class DataSeeder implements CommandLineRunner {

    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PermissionRepository permissionRepository;
    @Autowired private SubjectRepository subjectRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private SemesterRepository semesterRepository;
    @Autowired private GradeComponentRepository gradeComponentRepository;
    @Autowired private IdentityProfileService identityProfileService;
    @Autowired private SystemConfigService systemConfigService;
    @Autowired private PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        // 1. Seed Permissions & Roles
        Permission pManageUsers = createPermissionIfNotFound("USER_MANAGE");
        Permission pManageAcademic = createPermissionIfNotFound("ACADEMIC_MANAGE");
        Permission pManageGrades = createPermissionIfNotFound("GRADE_MANAGE");
        Permission pStudentLearn = createPermissionIfNotFound("STUDENT_LEARN");

        Role adminRole = createRoleIfNotFound("ADMIN", Set.of(pManageUsers, pManageAcademic, pManageGrades));
        Role lecturerRole = createRoleIfNotFound("LECTURER", Set.of(pManageGrades));
        Role studentRole = createRoleIfNotFound("STUDENT", Set.of(pStudentLearn));

        // 2. Seed Default Departments
        Department itDept = createDepartmentIfNotFound("Khoa Công nghệ Thông tin");
        createDepartmentIfNotFound("Khoa Kinh tế Vận tải");
        createDepartmentIfNotFound("Khoa Khoa học Cơ bản");

        // 3. Seed Default Grade Components
        createGradeComponentIfNotFound("ĐIỂM QUÁ TRÌNH", 0.4);
        createGradeComponentIfNotFound("ĐIỂM THI CUỐI KỲ", 0.6);

        // 4. Seed Default Active Semester if none exist
        if (semesterRepository.count() == 0) {
            Semester sem = new Semester();
            sem.setName("HK1 2025-2026");
            sem.setStartDate(LocalDate.of(2025, 9, 1));
            sem.setEndDate(LocalDate.of(2026, 1, 31));
            sem.setIsActive(true);
            sem.setIsRegistrationOpen(true);
            semesterRepository.save(sem);
        }

        // 5. Seed Default System Configs
        systemConfigService.ensureDefault(SystemConfigService.KEY_AI_SUGGESTION, "true", "Bật AI Advisor gợi ý học phần");
        systemConfigService.ensureDefault(SystemConfigService.KEY_PLAGIARISM_CHECK, "false", "Kiểm tra đạo văn khóa luận");
        systemConfigService.ensureDefault(SystemConfigService.KEY_AUTO_EMAIL, "true", "Tự động gửi thông báo");
        systemConfigService.ensureDefault(SystemConfigService.KEY_MAINTENANCE_MODE, "false", "Chế độ bảo trì hệ thống");

        // 6. Seed Default Accounts & Linked Profiles (Admin, Lecturer, Student)
        createStaffUserIfNotFound("admin1", "Trần Quản Trị", "admin1@sep.com", adminRole);
        createStaffUserIfNotFound("admin2", "Lê Hệ Thống", "admin2@sep.com", adminRole);

        User gv1 = createStaffUserIfNotFound("gv01", "Nguyễn Giảng Viên 1", "gv1@sep.com", lecturerRole);
        identityProfileService.getOrCreateLecturer(gv1, itDept.getId(), "Tiến sĩ", "GV01");

        User gv2 = createStaffUserIfNotFound("gv02", "Phạm Giảng Viên 2", "gv2@sep.com", lecturerRole);
        identityProfileService.getOrCreateLecturer(gv2, itDept.getId(), "Thạc sĩ", "GV02");

        User sv1 = createStudentUserIfNotFound("sv01", "Vũ Trí Dũng", "sv1@sep.com", studentRole, "022205001700", "23/11/2005", "Quảng Ninh", "Nam");
        identityProfileService.getOrCreateStudent(sv1);

        User sv2 = createStudentUserIfNotFound("sv02", "Hoàng Sinh Viên 2", "sv2@sep.com", studentRole, "022205001701", "01/01/2005", "Hà Nội", "Nam");
        identityProfileService.getOrCreateStudent(sv2);

        // 7. Seed Subjects & Constraints
        seedSubjectsPhase1();
        seedSubjectRelationsPhase2();
    }

    private void seedSubjectsPhase1() {
        createSubject("0101001202", "Giải tích 1", 3, false, true, "Cơ bản", null, null);
        createSubject("0101005004", "Pháp luật đại cương", 2, false, true, "Chính trị", null, null);
        createSubject("0101005105", "Triết học Mác - Lênin", 3, false, true, "Chính trị", null, null);
        createSubject("0101007201", "Đường lối quốc phòng và an ninh của đảng cộng sản VN(*)", 3, false, false, "Thể chất & QP-AN", null, null);
        createSubject("0101007202", "Công tác quốc phòng và an ninh(*)", 2, false, false, "Thể chất & QP-AN", null, null);
        createSubject("0101007203", "Quân sự chung(*)", 1, false, false, "Thể chất & QP-AN", null, null);
        createSubject("0101007204", "Kỹ thuật chiến đấu bộ binh và chiến thuật(*)", 2, false, false, "Thể chất & QP-AN", null, null);
        createSubject("0101122042", "Nhập môn ngành công nghệ thông tin", 3, false, true, "Chuyên ngành", null, null);
        createSubject("0101124101", "Kỹ thuật lập trình", 4, false, true, "Chuyên ngành", null, null);
        createSubject("0101001213", "Đại số", 3, false, true, "Cơ bản", null, null);
        createSubject("0101005106", "Kinh tế chính trị Mác - Lênin", 2, false, true, "Chính trị", null, null);
        createSubject("0101121000", "Cơ sở dữ liệu", 3, false, true, "Chuyên ngành", null, null);
        createSubject("0101122003", "Lập trình hướng đối tượng", 3, false, true, "Chuyên ngành", null, null);
        createSubject("0101122044", "Cấu trúc rời rạc", 4, false, true, "Chuyên ngành", null, null);
        createSubject("0101001215", "Xác suất thống kê và xử lý số liệu thực nghiệm", 3, false, true, "Cơ bản", null, null);
        createSubject("0101005107", "Chủ nghĩa xã hội khoa học", 2, false, true, "Chính trị", null, null);
        createSubject("0101124002", "Cấu trúc dữ liệu và giải thuật", 3, false, true, "Chuyên ngành", null, null);
        createSubject("0101121008", "Phân tích thiết kế hệ thống", 3, false, true, "Chuyên ngành", null, null);
        createSubject("0101122105", "Công nghệ phần mềm", 3, false, true, "Chuyên ngành", null, null);
        createSubject("0101123002", "Mạng máy tính", 3, false, true, "Chuyên ngành", null, null);
        createSubject("0101124003", "Phân tích thiết kế giải thuật", 3, false, true, "Chuyên ngành", null, null);
        createSubject("0101125000", "Kiến trúc máy tính", 3, false, true, "Chuyên ngành", null, null);
        createSubject("0101123033", "An toàn thông tin", 3, false, true, "Chuyên ngành", null, null);
        createSubject("0101125001", "Hệ điều hành", 3, false, true, "Chuyên ngành", null, null);
        createSubject("0101005102", "Tư tưởng Hồ Chí Minh", 2, false, true, "Chính trị", null, null);
        createSubject("0101121002", "Thiết kế cơ sở dữ liệu", 3, false, true, "Chuyên ngành", null, null);
        createSubject("0101121137", "Quản trị doanh nghiệp CNTT", 3, false, true, "Chuyên ngành", null, null);
        createSubject("0101122038", "Chuyên đề Hệ thống giao thông thông minh", 3, false, true, "Chuyên ngành", null, null);
        createSubject("0101123013", "Lập trình mạng", 3, false, true, "Chuyên ngành", null, null);
        createSubject("0101005108", "Lịch sử Đảng cộng sản Việt Nam", 2, false, true, "Chính trị", null, null);

        String grpTheChat = "Tự chọn Thể chất";
        createSubject("0101004116", "Bơi 1(*)", 2, true, false, "Thể chất & QP-AN", grpTheChat, 4);
        createSubject("0101004117", "Bơi 2(*)", 2, true, false, "Thể chất & QP-AN", grpTheChat, 4);
        createSubject("0101004118", "Điền kinh(*)", 2, true, false, "Thể chất & QP-AN", grpTheChat, 4);
        createSubject("0101004119", "Bóng chuyền(*)", 2, true, false, "Thể chất & QP-AN", grpTheChat, 4);
        createSubject("0101004120", "Bóng đá(*)", 2, true, false, "Thể chất & QP-AN", grpTheChat, 4);
        createSubject("0101004121", "Bóng rổ(*)", 2, true, false, "Thể chất & QP-AN", grpTheChat, 4);
        createSubject("0101004122", "Bóng bàn(*)", 2, true, false, "Thể chất & QP-AN", grpTheChat, 4);
        createSubject("0101004123", "Cờ vua(*)", 2, true, false, "Thể chất & QP-AN", grpTheChat, 4);
        createSubject("0101004124", "Thể dục(*)", 2, true, false, "Thể chất & QP-AN", grpTheChat, 4);
        createSubject("0101004125", "Thể dục thể hình căn bản - Fitness 1(*)", 2, true, false, "Thể chất & QP-AN", grpTheChat, 4);
        createSubject("0101004126", "Thể dục thể hình nâng cao - Fitness 2(*)", 2, true, false, "Thể chất & QP-AN", grpTheChat, 4);
        createSubject("0101004127", "Vovinam(*)", 2, true, false, "Thể chất & QP-AN", grpTheChat, 4);

        String grpTuChon12 = "Tự chọn (Cần 12 TC)";
        createSubject("0101080103", "Tư duy thiết kế và đổi mới sáng tạo", 3, true, true, "Cơ bản", grpTuChon12, 12);
        createSubject("0101121003", "Hệ quản trị cơ sở dữ liệu", 3, true, true, "Chuyên ngành", grpTuChon12, 12);
        createSubject("0101121031", "Lập trình Web", 3, true, true, "Chuyên ngành", grpTuChon12, 12);
        createSubject("0101122136", "Lập trình Java", 3, true, true, "Chuyên ngành", grpTuChon12, 12);
        createSubject("0101123043", "Thiết kế mạng", 3, true, true, "Chuyên ngành", grpTuChon12, 12);
        createSubject("0101123044", "Mạng máy tính nâng cao", 3, true, true, "Chuyên ngành", grpTuChon12, 12);
        createSubject("0101124006", "Thương mại điện tử", 3, true, true, "Chuyên ngành", grpTuChon12, 12);
        createSubject("0101124105", "Luật Công nghệ thông tin", 3, true, true, "Chuyên ngành", grpTuChon12, 12);
        createSubject("0101124111", "Internet vạn vật (IoT)", 3, true, true, "Chuyên ngành", grpTuChon12, 12);
        createSubject("0101125103", "Kỹ thuật truyền số liệu", 3, true, true, "Chuyên ngành", grpTuChon12, 12);
        createSubject("0101151010", "Kinh tế tuần hoàn và phát triển bền vững", 3, true, true, "Cơ bản", grpTuChon12, 12);
        createSubject("0101121033", "Trí tuệ nhân tạo", 3, true, true, "Chuyên ngành", grpTuChon12, 12);
        createSubject("0101121036", "Xử lý ảnh và thị giác máy tính", 3, true, true, "Chuyên ngành", grpTuChon12, 12);
        createSubject("0101122040", "Kiểm chứng phần mềm", 3, true, true, "Chuyên ngành", grpTuChon12, 12);
        createSubject("0101122041", "Khai thác dữ liệu", 3, true, true, "Chuyên ngành", grpTuChon12, 12);
        createSubject("0101123039", "Điện toán đám mây", 3, true, true, "Chuyên ngành", grpTuChon12, 12);
        createSubject("0101124008", "Công nghệ phần mềm nhúng", 3, true, true, "Chuyên ngành", grpTuChon12, 12);

        String grpTuChon9 = "Tự chọn Chuyên sâu (Cần 9 TC)";
        createSubject("0101121034", "Lập trình thiết bị di động", 3, true, true, "Chuyên ngành", grpTuChon9, 9);
        createSubject("0101122010", "XD phần mềm hướng đối tượng", 3, true, true, "Chuyên ngành", grpTuChon9, 9);
        createSubject("0101122039", "Đồ án thực tế công nghệ phần mềm", 3, true, true, "Chuyên ngành", grpTuChon9, 9);
        createSubject("0101123005", "Quản trị mạng", 3, true, true, "Chuyên ngành", grpTuChon9, 9);
        createSubject("0101123015", "Quản trị dự án CNTT", 3, true, true, "Chuyên ngành", grpTuChon9, 9);
        createSubject("0101123038", "An ninh mạng", 3, true, true, "Chuyên ngành", grpTuChon9, 9);

        String grpTotNghiep = "Tự chọn Tốt nghiệp (Cần 12 TC)";
        createSubject("0101122045", "Chuyên đề - Phát triển hệ thống thông minh", 4, true, true, "Chuyên ngành", grpTotNghiep, 12);
        createSubject("0101123046", "Chuyên đề - Hệ thống mạng và bảo mật", 4, true, true, "Chuyên ngành", grpTotNghiep, 12);
        createSubject("0101124014", "Chuyên đề - Các giải thuật tối ưu", 4, true, true, "Chuyên ngành", grpTotNghiep, 12);
        createSubject("0101126100", "Thực tập tốt nghiệp", 4, true, true, "Chuyên ngành", grpTotNghiep, 12);
        createSubject("0101126201", "Khóa luận tốt nghiệp", 8, true, true, "Chuyên ngành", grpTotNghiep, 12);
        createSubject("0101126202", "Học kỳ doanh nghiệp", 12, true, true, "Chuyên ngành", grpTotNghiep, 12);
    }

    private void seedSubjectRelationsPhase2() {
        // Môn học trước (a)
        addPreviousSubject("0101005106", "0101005105");
        addPreviousSubject("0101005107", "0101005106", "0101005105");
        addPreviousSubject("0101005102", "0101005107");
        addPreviousSubject("0101005108", "0101005102");

        addPreviousSubject("0101122003", "0101124101");
        addPreviousSubject("0101122044", "0101124101");
        addPreviousSubject("0101124002", "0101124101");
        addPreviousSubject("0101121008", "0101121000");
        addPreviousSubject("0101124003", "0101124002");
        addPreviousSubject("0101125001", "0101125000");
        addPreviousSubject("0101121002", "0101121000", "0101122044", "0101124101");
        addPreviousSubject("0101122038", "0101124101");
        addPreviousSubject("0101123013", "0101124101", "0101123002");

        addPreviousSubject("0101121003", "0101121000");
        addPreviousSubject("0101121031", "0101121000", "0101124101");
        addPreviousSubject("0101122136", "0101122003", "0101124101");
        addPreviousSubject("0101123043", "0101123002");
        addPreviousSubject("0101124111", "0101124101");
        addPreviousSubject("0101125103", "0101123002");
        addPreviousSubject("0101121034", "0101121000", "0101124101", "0101122003");
        addPreviousSubject("0101122010", "0101122003", "0101122105");
        addPreviousSubject("0101122039", "0101124101", "0101122105");
        addPreviousSubject("0101123005", "0101123002");
        addPreviousSubject("0101123015", "0101122105");
        addPreviousSubject("0101123038", "0101123002");
        addPreviousSubject("0101121033", "0101124002");
        addPreviousSubject("0101121036", "0101124002");
        addPreviousSubject("0101122040", "0101122105");
        addPreviousSubject("0101122041", "0101124101");
        addPreviousSubject("0101123039", "0101123002");
        addPreviousSubject("0101124008", "0101124101", "0101125000");

        addPreviousSubject("0101122045", "0101122038", "0101123013", "0101005108");
        addPreviousSubject("0101123046", "0101122038", "0101123013", "0101005108");
        addPreviousSubject("0101124014", "0101122038", "0101123013", "0101005108");
        addPreviousSubject("0101126100", "0101121008", "0101122105", "0101123013", "0101124003");
        addPreviousSubject("0101126201", "0101122038", "0101123013", "0101005108");
        addPreviousSubject("0101126202", "0101122038", "0101123013", "0101005108");

        // Môn tiên quyết cốt lõi (b)
        addPrerequisiteSubject("0101124002", "0101124101");
        addPrerequisiteSubject("0101124003", "0101124002");
        addPrerequisiteSubject("0101122003", "0101124101");
        addPrerequisiteSubject("0101121002", "0101121000");
        addPrerequisiteSubject("0101126201", "0101122105", "0101121008");
    }

    private void createSubject(String code, String name, int credits, boolean isElective, boolean isGpa, String category, String groupName, Integer requiredCredits) {
        if (!subjectRepository.existsBySubjectCode(code)) {
            Subject subject = new Subject();
            subject.setSubjectCode(code);
            subject.setName(name);
            subject.setCredits(credits);
            subject.setIsElective(isElective);
            subject.setIsCalculatedInGpa(isGpa);
            subject.setCategory(category);
            subject.setElectiveGroupName(groupName);
            subject.setRequiredElectiveCredits(requiredCredits);
            subjectRepository.save(subject);
        }
    }

    private void addPreviousSubject(String mainSubjectCode, String... previousSubjectCodes) {
        subjectRepository.findBySubjectCode(mainSubjectCode).ifPresent(mainSubject -> {
            for (String code : previousSubjectCodes) {
                subjectRepository.findBySubjectCode(code).ifPresent(prev -> mainSubject.getPreviousSubjects().add(prev));
            }
            subjectRepository.save(mainSubject);
        });
    }

    private void addPrerequisiteSubject(String mainSubjectCode, String... prereqCodes) {
        subjectRepository.findBySubjectCode(mainSubjectCode).ifPresent(mainSubject -> {
            for (String code : prereqCodes) {
                subjectRepository.findBySubjectCode(code).ifPresent(pre -> mainSubject.getPrerequisiteSubjects().add(pre));
            }
            subjectRepository.save(mainSubject);
        });
    }

    private Permission createPermissionIfNotFound(String name) {
        return permissionRepository.findByName(name).orElseGet(() -> {
            Permission p = new Permission();
            p.setName(name);
            return permissionRepository.save(p);
        });
    }

    private Role createRoleIfNotFound(String name, Set<Permission> perms) {
        return roleRepository.findByName(name).map(role -> {
            if (role.getPermissions() == null || role.getPermissions().isEmpty()) {
                role.setPermissions(new HashSet<>(perms));
                return roleRepository.save(role);
            }
            return role;
        }).orElseGet(() -> {
            Role role = new Role();
            role.setName(name);
            role.setPermissions(new HashSet<>(perms));
            return roleRepository.save(role);
        });
    }

    private Department createDepartmentIfNotFound(String name) {
        return departmentRepository.findByName(name).orElseGet(() -> {
            Department d = new Department();
            d.setName(name);
            return departmentRepository.save(d);
        });
    }

    private void createGradeComponentIfNotFound(String name, double weight) {
        if (gradeComponentRepository.findByNameIgnoreCase(name).isEmpty()) {
            GradeComponent gc = new GradeComponent();
            gc.setName(name);
            gc.setWeight(weight);
            gradeComponentRepository.save(gc);
        }
    }

    private User createStaffUserIfNotFound(String username, String fullName, String email, Role role) {
        Optional<User> existing = userRepository.findByUsername(username);
        if (existing.isPresent()) {
            return existing.get();
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode("123456"));
        user.setFullName(fullName);
        user.setEmail(email);
        user.setStatus("ACTIVE");
        user.setTokenVersion(0);
        user.setCreatedAt(LocalDateTime.now());
        user.setRoles(new HashSet<>(Set.of(role)));
        return userRepository.save(user);
    }

    private User createStudentUserIfNotFound(String username, String fullName, String email, Role role, String studentCode, String dob, String place, String gender) {
        Optional<User> existing = userRepository.findByUsername(username);
        if (existing.isPresent()) {
            User user = existing.get();
            if (user.getStudentCode() == null && studentCode != null) {
                user.setStudentCode(studentCode);
                user.setDateOfBirth(dob);
                user.setPlaceOfBirth(place);
                user.setGender(gender);
                user.setMajor("Công nghệ thông tin");
                user.setBatch("2023");
                return userRepository.save(user);
            }
            return user;
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode("123456"));
        user.setFullName(fullName);
        user.setEmail(email);
        user.setStatus("ACTIVE");
        user.setTokenVersion(0);
        user.setCreatedAt(LocalDateTime.now());
        user.setStudentCode(studentCode);
        user.setDateOfBirth(dob);
        user.setPlaceOfBirth(place);
        user.setGender(gender);
        user.setMajor("Công nghệ thông tin");
        user.setBatch("2023");
        user.setRoles(new HashSet<>(Set.of(role)));
        return userRepository.save(user);
    }
}
