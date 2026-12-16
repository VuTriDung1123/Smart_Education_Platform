package com.sep.core_service.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sep.core_service.entity.Lecturer;

@Repository
public interface LecturerRepository extends JpaRepository<Lecturer, UUID> {
    Optional<Lecturer> findByUserId(UUID userId);
    boolean existsByLecturerCode(String lecturerCode);
    long countByDepartmentId(UUID departmentId);
}
