package com.sep.core_service;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sep.core_service.entity.Role;
import com.sep.core_service.entity.User;
import com.sep.core_service.repository.RoleRepository;
import com.sep.core_service.repository.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecurityAndRbacIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String loginAndGetToken(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("username", username, "password", password))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    @DisplayName("RBAC: /api/users requires ADMIN role and never leaks password hash or faceVector")
    void testUsersEndpointRbacAndNoSensitiveLeak() throws Exception {
        // 1. Unauthenticated -> 401
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // 2. STUDENT -> 403
        String studentToken = loginAndGetToken("sv01", "123456");
        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // 3. LECTURER -> 403
        String lecturerToken = loginAndGetToken("gv01", "123456");
        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + lecturerToken))
                .andExpect(status().isForbidden());

        // 4. ADMIN -> 200 and zero password/faceVector leakage
        String adminToken = loginAndGetToken("admin1", "123456");
        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("\"password\""))))
                .andExpect(content().string(not(containsString("$2a$"))))
                .andExpect(content().string(not(containsString("\"faceVector\""))));
    }

    @Test
    @DisplayName("SYS-01 Regression: Malformed/expired Bearer token on /api/auth/login must not cause 500 lockout")
    void testLoginSucceedsEvenWithMalformedBearerToken() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .header("Authorization", "Bearer expired.or.malformed.jwt.token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("username", "sv01", "password", "123456"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.username").value("sv01"));
    }

    @Test
    @DisplayName("Wrong password returns 401 JSON (not 500), and INACTIVE account returns 403")
    void testLoginErrorsAndInactiveAccount() throws Exception {
        // Wrong password -> 401
        mockMvc.perform(post("/api/auth/login")
                        .with(req -> { req.setRemoteAddr("10.0.0.51"); return req; })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("username", "sv01", "password", "wrongpass"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // Create temporary INACTIVE user inside rollback transaction
        Role studentRole = roleRepository.findByName("STUDENT").orElseThrow();
        User inactive = new User();
        inactive.setUsername("locked_test_user");
        inactive.setEmail("locked_test_user@sep.edu.vn");
        inactive.setFullName("Locked Student");
        inactive.setPassword(passwordEncoder.encode("123456"));
        inactive.setStatus("INACTIVE");
        inactive.setRoles(Set.of(studentRole));
        userRepository.save(inactive);

        mockMvc.perform(post("/api/auth/login")
                        .with(req -> { req.setRemoteAddr("10.0.0.52"); return req; })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("username", "locked_test_user", "password", "123456"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @DisplayName("Privilege escalation defense: /api/users/register ignores injected ADMIN role and forces STUDENT")
    void testSelfRegisterCannotEscalateToAdmin() throws Exception {
        String payload = """
                {
                  "username": "sec_new_student",
                  "password": "Password123!",
                  "fullName": "New Self Registered Student",
                  "email": "sec_new_student@sep.edu.vn",
                  "role": "ADMIN",
                  "roles": [{"name": "ADMIN"}]
                }
                """;

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("sec_new_student"))
                .andExpect(jsonPath("$.roles[0].name").value("STUDENT"));

        User saved = userRepository.findByUsername("sec_new_student").orElse(null);
        assertNotNull(saved);
        assertEquals(1, saved.getRoles().size());
        assertEquals("STUDENT", saved.getRoles().iterator().next().getName());
    }

    @Test
    @DisplayName("IDOR protection: Student sv01 cannot view sv02 portal data or transcript")
    void testStudentIdorBlocked() throws Exception {
        User sv02 = userRepository.findByUsername("sv02").orElseThrow();
        UUID sv02Id = sv02.getId();
        String sv01Token = loginAndGetToken("sv01", "123456");

        mockMvc.perform(get("/api/student-portal/me/" + sv02Id)
                        .header("Authorization", "Bearer " + sv01Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/grades/transcript/" + sv02Id)
                        .header("Authorization", "Bearer " + sv01Token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Logout increments tokenVersion and immediately invalidates previously issued JWT")
    void testLogoutRevokesJwt() throws Exception {
        String token = loginAndGetToken("sv01", "123456");

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("sv01"));

        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        // Reusing old token must be rejected with 401
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Active semester endpoint requires authentication and returns 200 for any logged-in user")
    void testActiveSemesterRequiresAuth() throws Exception {
        mockMvc.perform(get("/api/semesters/active"))
                .andExpect(status().isUnauthorized());

        String svToken = loginAndGetToken("sv01", "123456");
        mockMvc.perform(get("/api/semesters/active")
                        .header("Authorization", "Bearer " + svToken))
                .andExpect(status().isOk());
    }
}
