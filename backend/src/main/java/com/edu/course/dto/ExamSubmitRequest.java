package com.edu.course.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class ExamSubmitRequest {
    @NotEmpty(message = "答题列表不能为空")
    private List<ExamAnswerItem> answers;
}