package com.sep.core_service.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sep.core_service.entity.SurveyResponse;

@Repository
public interface SurveyResponseRepository extends JpaRepository<SurveyResponse, UUID> {
    List<SurveyResponse> findBySurveyId(UUID surveyId);
    List<SurveyResponse> findBySurveyIdIn(Collection<UUID> surveyIds);
    List<SurveyResponse> findByStudentId(UUID studentId);
    boolean existsBySurveyIdAndStudentId(UUID surveyId, UUID studentId);
    long countBySurveyId(UUID surveyId);
    void deleteBySurveyId(UUID surveyId);
}
