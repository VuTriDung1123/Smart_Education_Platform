package com.sep.core_service.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sep.core_service.entity.Enrollment;

@Repository
public interface EnrollmentRepository extends JpaRepository<Enrollment, UUID> {
    List<Enrollment> findByStudent_User_Id(UUID userId);
    List<Enrollment> findByStudent_User_IdAndStatus(UUID userId, String status);
    List<Enrollment> findByCourseClassId(UUID courseClassId);
    List<Enrollment> findByCourseClassIdAndStatus(UUID courseClassId, String status);
    long countByCourseClassIdAndStatus(UUID courseClassId, String status);
    Optional<Enrollment> findByStudentIdAndCourseClassId(UUID studentId, UUID courseClassId);
    boolean existsByStudentIdAndCourseClassIdAndStatus(UUID studentId, UUID courseClassId, String status);
    boolean existsByStudentIdAndCourseClass_Subject_IdAndStatus(UUID studentId, UUID subjectId, String status);
    long countByStudentId(UUID studentId);
    long countByCourseClassId(UUID courseClassId);
}
