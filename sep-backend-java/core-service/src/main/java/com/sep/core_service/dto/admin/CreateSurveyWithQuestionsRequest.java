package com.sep.core_service.dto.admin;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class CreateSurveyWithQuestionsRequest {
    @NotNull(message = "Vui lòng chọn lớp học phần")
    private UUID classId;

    @NotBlank(message = "Tiêu đề khảo sát không được để trống")
    private String title;

    private Boolean isActive = true;

    @Valid
    private List<QuestionItem> questions;

    @Getter @Setter
    public static class QuestionItem {
        @NotBlank(message = "Nội dung câu hỏi không được để trống")
        private String questionText;

        @NotBlank(message = "Loại câu hỏi không được để trống")
        private String questionType; // RATING, MULTIPLE_CHOICE, TEXT

        private List<String> options;
    }
}
