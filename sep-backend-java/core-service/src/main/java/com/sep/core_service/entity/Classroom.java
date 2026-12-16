package com.sep.core_service.entity;

import java.util.UUID;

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
@Table(name = "classrooms")
@Getter @Setter
public class Classroom {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String classCode;

    @ManyToOne
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne
    @JoinColumn(name = "lecturer_id")
    private User lecturer;

    @ManyToOne
    @JoinColumn(name = "semester_id")
    private Semester semesterEntity;

    @Column(length = 20)
    private String semester = "HK1";

    @Column(length = 20)
    private String academicYear = "2025-2026";

    private String status = "OPEN";

    @Column(name = "is_locked", nullable = false)
    private Boolean isLocked = false;

    @Column(name = "max_capacity", nullable = false)
    private Integer maxCapacity = 40;

    private Integer dayOfWeek;
    private Integer session;
    private String tiet;
    private String time;
    private String room;
}
