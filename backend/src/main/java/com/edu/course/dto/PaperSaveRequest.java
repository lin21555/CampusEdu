package com.edu.course.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 试卷保存请求
 * - examType: CHAPTER（章节测试）/ FORMAL（正式考试）
 */
@Data
public class PaperSaveRequest {
    private Long id;
    /** 试卷类型 */
    @NotBlank(message = "试卷类型必填")
    private String examType;
    @NotNull(message = "课程 id 必填")
    private Long courseId;
    /** CHAPTER 类型必填 */
    private Long chapterId;
    @NotBlank(message = "试卷标题必填")
    private String title;
    private Integer durationMin;
    private Integer totalScore;
    private Integer passScore;
    /** FORMAL 才用 */
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer status;
    /** 题目 id 列表（按顺序） */
    private List<Long> questionIds;
}