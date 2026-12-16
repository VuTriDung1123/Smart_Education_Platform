package com.sep.core_service.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sep.core_service.entity.SurveyAnswer;

@Repository
public interface SurveyAnswerRepository extends JpaRepository<SurveyAnswer, UUID> {
    List<SurveyAnswer> findByResponseIdIn(Collection<UUID> responseIds);
    List<SurveyAnswer> findByQuestionId(UUID questionId);
    void deleteByResponseIdIn(Collection<UUID> responseIds);
}
