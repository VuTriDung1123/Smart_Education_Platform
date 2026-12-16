package com.sep.core_service.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sep.core_service.entity.AttendanceSession;

@Repository
public interface AttendanceSessionRepository extends JpaRepository<AttendanceSession, UUID> {
    List<AttendanceSession> findByCourseClassId(UUID courseClassId);
    List<AttendanceSession> findByCourseClassIdOrderBySessionDateDescCreatedAtDesc(UUID courseClassId);
    long countByCourseClassId(UUID courseClassId);
}
