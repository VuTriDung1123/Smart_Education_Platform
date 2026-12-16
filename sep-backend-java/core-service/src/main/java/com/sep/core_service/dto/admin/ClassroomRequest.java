package com.sep.core_service.dto.admin;

import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class ClassroomRequest {
    @NotBlank(message = "Mã lớp học không được để trống")
    private String classCode;

    @NotNull(message = "Vui lòng chọn môn học")
    private UUID subjectId;

    private UUID lecturerId;
    private UUID semesterId;
    private String semester;
    private String academicYear;
    private String status;

    @Min(value = 1, message = "Sĩ số tối đa tối thiểu là 1")
    @Max(value = 300, message = "Sĩ số tối đa không vượt quá 300")
    private Integer maxCapacity;

    @Min(value = 2, message = "Thứ phải từ 2 đến 8 (Chủ nhật)")
    @Max(value = 8, message = "Thứ phải từ 2 đến 8 (Chủ nhật)")
    private Integer dayOfWeek;

    @Min(value = 1, message = "Ca học phải từ 1 đến 6")
    @Max(value = 6, message = "Ca học phải từ 1 đến 6")
    private Integer session;

    private String tiet;
    private String time;
    private String room;
}
