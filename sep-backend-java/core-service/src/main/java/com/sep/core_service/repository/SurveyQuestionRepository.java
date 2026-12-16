package com.sep.core_service.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sep.core_service.entity.SurveyQuestion;

@Repository
public interface SurveyQuestionRepository extends JpaRepository<SurveyQuestion, UUID> {
    List<SurveyQuestion> findBySurveyId(UUID surveyId);
    List<SurveyQuestion> findBySurveyIdIn(Collection<UUID> surveyIds);
    long countBySurveyId(UUID surveyId);
    void deleteBySurveyId(UUID surveyId);
}
