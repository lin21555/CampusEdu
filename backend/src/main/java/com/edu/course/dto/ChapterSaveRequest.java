package com.edu.course.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 章节保存请求（新增 / 更新 共用）
 */
@Data
public class ChapterSaveRequest {

    /** 更新时必填 */
    private Long id;
    @NotNull(message = "课程 id 必填")
    private Long courseId;
    private Long parentId;
    @NotBlank(message = "章节标题不能为空")
    private String title;
    private Integer sort;
}
