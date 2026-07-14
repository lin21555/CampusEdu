package com.edu.course.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 笔记保存请求（新增/修改共用）
 */
@Data
public class NoteSaveRequest {

    /** id 为空表示新增 */
    private Long id;

    @NotNull
    private Long courseId;

    /** 可空 */
    private Long videoId;

    @NotBlank
    private String content;
}