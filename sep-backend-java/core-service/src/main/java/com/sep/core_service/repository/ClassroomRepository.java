package com.sep.core_service.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sep.core_service.entity.Classroom;

@Repository
public interface ClassroomRepository extends JpaRepository<Classroom, UUID> {
    boolean existsByClassCode(String classCode);
    List<Classroom> findByLecturerId(UUID lecturerId);
    List<Classroom> findByStatus(String status);
    long countBySubjectId(UUID subjectId);
    boolean existsByLecturerId(UUID lecturerId);
    boolean existsBySemesterEntityId(UUID semesterId);
}
