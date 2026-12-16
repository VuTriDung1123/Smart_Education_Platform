package com.sep.core_service.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sep.core_service.entity.GradeScore;

@Repository
public interface GradeScoreRepository extends JpaRepository<GradeScore, UUID> {
    List<GradeScore> findByEnrollmentId(UUID enrollmentId);
    List<GradeScore> findByEnrollmentIdIn(Collection<UUID> enrollmentIds);
    Optional<GradeScore> findByEnrollmentIdAndComponentId(UUID enrollmentId, UUID componentId);
}
