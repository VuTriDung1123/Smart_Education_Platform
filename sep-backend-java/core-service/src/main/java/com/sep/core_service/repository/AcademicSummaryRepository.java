package com.sep.core_service.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sep.core_service.entity.AcademicSummary;

@Repository
public interface AcademicSummaryRepository extends JpaRepository<AcademicSummary, UUID> {
    Optional<AcademicSummary> findByStudentId(UUID studentId);
}
