package com.sep.core_service.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sep.core_service.entity.GradeComponent;

@Repository
public interface GradeComponentRepository extends JpaRepository<GradeComponent, UUID> {
    Optional<GradeComponent> findByNameIgnoreCase(String name);
}
