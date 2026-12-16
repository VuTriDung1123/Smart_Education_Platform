package com.sep.core_service.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sep.core_service.entity.ThesisRegistration;

@Repository
public interface ThesisRegistrationRepository extends JpaRepository<ThesisRegistration, UUID> {
    List<ThesisRegistration> findByTopicId(UUID topicId);
    List<ThesisRegistration> findByTopicIdIn(Collection<UUID> topicIds);
    List<ThesisRegistration> findByStudentId(UUID studentId);
    Optional<ThesisRegistration> findByTopicIdAndStudentId(UUID topicId, UUID studentId);
    boolean existsByTopicIdAndStudentId(UUID topicId, UUID studentId);
    boolean existsByTopicIdAndStatus(UUID topicId, String status);
    boolean existsByStudentIdAndStatus(UUID studentId, String status);
}
