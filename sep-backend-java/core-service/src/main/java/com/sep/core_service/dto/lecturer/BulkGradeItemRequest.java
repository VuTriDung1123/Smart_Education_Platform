package com.sep.core_service.dto.lecturer;

import java.util.UUID;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class BulkGradeItemRequest {
    @NotNull(message = "Thiếu mã sinh viên")
    private UUID studentId;

    @DecimalMin(value = "0.0", message = "Điểm quá trình phải từ 0 đến 10")
    @DecimalMax(value = "10.0", message = "Điểm quá trình phải từ 0 đến 10")
    private Double processScore;

    @DecimalMin(value = "0.0", message = "Điểm thi phải từ 0 đến 10")
    @DecimalMax(value = "10.0", message = "Điểm thi phải từ 0 đến 10")
    private Double finalScore;
}
