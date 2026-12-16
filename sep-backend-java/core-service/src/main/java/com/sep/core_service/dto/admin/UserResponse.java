package com.sep.core_service.dto.admin;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UserResponse {
    private final UUID id;
    private final String username;
    private final String email;
    private final String fullName;
    private final String status;
    private final String studentCode;
    private final String lecturerCode;
    private final UUID departmentId;
    private final String departmentName;
    private final String degree;
    private final String major;
    private final String batch;
    private final String phone;
    private final String avatarUrl;
    private final LocalDateTime createdAt;
    private final List<RoleItem> roles;

    @Getter
    @Builder
    public static class RoleItem {
        private final Integer id;
        private final String name;
    }
}
