package com.sep.core_service.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sep.core_service.entity.ThesisSubmission;

@Repository
public interface ThesisSubmissionRepository extends JpaRepository<ThesisSubmission, UUID> {
    List<ThesisSubmission> findByTopicId(UUID topicId);
    List<ThesisSubmission> findByTopicIdIn(Collection<UUID> topicIds);
    List<ThesisSubmission> findByStudentId(UUID studentId);
    Optional<ThesisSubmission> findByTopicIdAndStudentId(UUID topicId, UUID studentId);
}
