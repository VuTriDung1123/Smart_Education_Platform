package com.sep.core_service.service;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.sep.core_service.entity.Classroom;
import com.sep.core_service.exception.ForbiddenException;
import com.sep.core_service.exception.ResourceNotFoundException;
import com.sep.core_service.repository.ClassroomRepository;
import com.sep.core_service.security.SecurityUtils;

@Service
public class ClassroomOwnershipService {

    @Autowired private ClassroomRepository classroomRepository;

    public Classroom getClassroomAndVerifyLecturer(UUID classId) {
        Classroom classroom = classroomRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy Lớp học phần!"));

        if (SecurityUtils.isAdmin()) {
            return classroom;
        }
        UUID currentUserId = SecurityUtils.currentUserId();
        if (classroom.getLecturer() == null || !classroom.getLecturer().getId().equals(currentUserId)) {
            throw new ForbiddenException("Bạn không phải giảng viên phụ trách lớp học phần này!");
        }
        return classroom;
    }

    public UUID resolveAndVerifyLecturerId(UUID requestedLecturerId) {
        UUID currentUserId = SecurityUtils.currentUserId();
        if (requestedLecturerId == null) {
            return currentUserId;
        }
        if (!SecurityUtils.isAdmin() && !requestedLecturerId.equals(currentUserId)) {
            throw new ForbiddenException("Bạn không có quyền truy cập dữ liệu của giảng viên khác!");
        }
        return requestedLecturerId;
    }
}
