package com.sep.core_service.dto.lecturer;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class GradeSubmissionRequest {
    @NotNull(message = "Điểm số không được để trống")
    @DecimalMin(value = "0.0", message = "Điểm bài tập phải từ 0 đến 10")
    @DecimalMax(value = "10.0", message = "Điểm bài tập phải từ 0 đến 10")
    private Double score;

    private String feedback;
    private Boolean applyLatePenalty = false;
}
