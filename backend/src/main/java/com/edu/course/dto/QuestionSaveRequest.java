package com.edu.course.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 题库保存请求
 */
@Data
public class QuestionSaveRequest {
    private Long id;
    @NotNull(message = "课程 id 必填")
    private Long courseId;
    private Long chapterId;
    @NotBlank(message = "题型必填")
    private String type;
    private Integer difficulty;
    @NotBlank(message = "题干不能为空")
    private String stem;
    /** JSON 字符串：{"A":"...","B":"..."} */
    private String options;
    @NotBlank(message = "答案不能为空")
    private String answer;
    private String analysis;
    private Integer score;
}