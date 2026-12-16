package com.sep.core_service.dto.admin;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class SubjectRequest {
    @NotBlank(message = "Mã học phần không được để trống")
    private String subjectCode;

    @NotBlank(message = "Tên môn học không được để trống")
    private String name;

    @NotNull(message = "Số tín chỉ không được để trống")
    @Min(value = 1, message = "Số tín chỉ tối thiểu là 1")
    @Max(value = 15, message = "Số tín chỉ tối đa là 15")
    private Integer credits;

    private Boolean isCalculatedInGpa = true;
    private Boolean isElective = false;
    private String category = "Chuyên ngành";
    private String electiveGroupName;
    private Integer requiredElectiveCredits;
    private String description;

    private List<UUID> previousSubjectIds;
    private List<UUID> prerequisiteSubjectIds;
    private List<UUID> corequisiteSubjectIds;
}
