package com.sep.core_service.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "attendance_sessions")
@Getter @Setter
public class AttendanceSession {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne
    @JoinColumn(name = "class_id", nullable = false)
    private Classroom courseClass;

    @Column(nullable = false)
    private LocalDate sessionDate;

    private Boolean isFaceRequired = false;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "qr_token", length = 64)
    private String qrToken;

    @CreationTimestamp
    @Column(name = "created_at")
    private LocalDateTime createdAt;
}
