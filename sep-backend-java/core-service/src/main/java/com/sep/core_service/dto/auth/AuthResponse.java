package com.sep.core_service.dto.auth;

import java.util.List;
import java.util.UUID;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AuthResponse {
    private final String token;
    private final String message;
    private final UUID userId;
    private final String username;
    private final String fullName;
    private final String email;
    private final String avatarUrl;
    private final List<String> roles;
}
