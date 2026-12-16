package com.sep.core_service.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sep.core_service.entity.ThesisTopic;

@Repository
public interface ThesisTopicRepository extends JpaRepository<ThesisTopic, UUID> {
    List<ThesisTopic> findBySupervisorId(UUID supervisorId);
}
