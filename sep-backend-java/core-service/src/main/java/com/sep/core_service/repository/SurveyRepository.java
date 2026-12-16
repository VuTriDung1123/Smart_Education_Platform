package com.sep.core_service.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sep.core_service.entity.Survey;

@Repository
public interface SurveyRepository extends JpaRepository<Survey, UUID> {
    List<Survey> findByCourseClassId(UUID courseClassId);
    List<Survey> findByCourseClassIdInAndIsActiveTrueOrderByCreatedAtDesc(Collection<UUID> courseClassIds);
    List<Survey> findAllByOrderByCreatedAtDesc();
    long countByCourseClassId(UUID courseClassId);
}
