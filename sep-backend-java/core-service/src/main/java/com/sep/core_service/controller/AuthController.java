package com.sep.core_service.controller;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sep.core_service.dto.auth.AuthResponse;
import com.sep.core_service.dto.auth.ChangePasswordRequest;
import com.sep.core_service.dto.auth.LoginRequest;
import com.sep.core_service.entity.Role;
import com.sep.core_service.entity.User;
import com.sep.core_service.exception.BadRequestException;
import com.sep.core_service.exception.ForbiddenException;
import com.sep.core_service.exception.ResourceNotFoundException;
import com.sep.core_service.exception.TooManyRequestsException;
import com.sep.core_service.exception.UnauthorizedException;
import com.sep.core_service.repository.UserRepository;
import com.sep.core_service.security.LoginRateLimiter;
import com.sep.core_service.security.SecurityUtils;
import com.sep.core_service.utils.JwtUtils;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired private UserRepository userRepository;
    @Autowired private JwtUtils jwtUtils;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private LoginRateLimiter loginRateLimiter;

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest loginRequest, HttpServletRequest request) {
        String username = loginRequest.getUsername().trim();
        String rateKey = request.getRemoteAddr() + ":" + username.toLowerCase();

        if (loginRateLimiter.isBlocked(rateKey)) {
            throw new TooManyRequestsException("Bạn đã đăng nhập sai quá nhiều lần. Vui lòng thử lại sau 5 phút!");
        }

        User user = userRepository.findByUsername(username).orElse(null);
        if (user == null || !passwordEncoder.matches(loginRequest.getPassword(), user.getPassword())) {
            loginRateLimiter.recordFailure(rateKey);
            throw new UnauthorizedException("Tên đăng nhập hoặc mật khẩu không chính xác!");
        }

        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            throw new ForbiddenException("Tài khoản của bạn đã bị khóa hoặc tạm ngừng hoạt động. Vui lòng liên hệ Quản trị viên!");
        }

        loginRateLimiter.reset(rateKey);

        List<String> roles = user.getRoles() == null ? List.of()
                : user.getRoles().stream().map(Role::getName).sorted().collect(Collectors.toList());

        int tokenVersion = user.getTokenVersion() != null ? user.getTokenVersion() : 0;
        String token = jwtUtils.generateToken(user.getUsername(), user.getId(), roles, tokenVersion);

        return ResponseEntity.ok(AuthResponse.builder()
                .token(token)
                .message("Đăng nhập thành công!")
                .userId(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .avatarUrl(user.getAvatarUrl())
                .roles(roles)
                .build());
    }

    @GetMapping("/me")
    public ResponseEntity<AuthResponse> getCurrentUser() {
        User user = userRepository.findById(SecurityUtils.currentUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản!"));

        List<String> roles = user.getRoles() == null ? List.of()
                : user.getRoles().stream().map(Role::getName).sorted().collect(Collectors.toList());

        return ResponseEntity.ok(AuthResponse.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .avatarUrl(user.getAvatarUrl())
                .roles(roles)
                .build());
    }

    @PutMapping("/change-password")
    public ResponseEntity<Map<String, String>> changePassword(@Valid @RequestBody ChangePasswordRequest req) {
        User user = userRepository.findById(SecurityUtils.currentUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản!"));

        if (!passwordEncoder.matches(req.getCurrentPassword(), user.getPassword())) {
            throw new BadRequestException("Mật khẩu hiện tại không chính xác!");
        }
        if (passwordEncoder.matches(req.getNewPassword(), user.getPassword())) {
            throw new BadRequestException("Mật khẩu mới phải khác mật khẩu hiện tại!");
        }

        user.setPassword(passwordEncoder.encode(req.getNewPassword()));
        int nextVer = (user.getTokenVersion() != null ? user.getTokenVersion() : 0) + 1;
        user.setTokenVersion(nextVer);
        userRepository.save(user);

        List<String> roles = user.getRoles() == null ? List.of()
                : user.getRoles().stream().map(Role::getName).sorted().collect(Collectors.toList());
        String newToken = jwtUtils.generateToken(user.getUsername(), user.getId(), roles, nextVer);

        return ResponseEntity.ok(Map.of(
                "message", "Đổi mật khẩu thành công!",
                "token", newToken
        ));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout() {
        User user = userRepository.findById(SecurityUtils.currentUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản!"));

        int nextVer = (user.getTokenVersion() != null ? user.getTokenVersion() : 0) + 1;
        user.setTokenVersion(nextVer);
        userRepository.save(user);

        return ResponseEntity.ok(Map.of("message", "Đăng xuất thành công!"));
    }
}
