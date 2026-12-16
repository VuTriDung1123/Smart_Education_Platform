package com.sep.core_service.dto.lecturer;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class AssignmentRequest {
    @NotBlank(message = "Tên bài tập không được để trống")
    private String title;

    private String description;
    private String deadline;
    private String fileUrl;
    private Boolean isLateSubmissionAllowed = true;

    @DecimalMin(value = "0.0", message = "Phần trăm trừ điểm trễ phải từ 0 đến 100")
    @DecimalMax(value = "100.0", message = "Phần trăm trừ điểm trễ phải từ 0 đến 100")
    private Double latePenaltyPercentage = 0.0;
}
