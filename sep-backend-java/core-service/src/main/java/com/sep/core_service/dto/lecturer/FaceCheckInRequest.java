package com.sep.core_service.dto.lecturer;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class FaceCheckInRequest {
    @NotNull(message = "Thiếu mã phiên điểm danh")
    private UUID sessionId;

    private List<Double> liveFaceVector;
}
