package com.edu.course.dto;

import lombok.Data;

/**
 * 笔记查询参数
 */
@Data
public class NoteQuery {
    private Long courseId;
    /** 可空：按视频过滤 */
    private Long videoId;
    /** 可空：关键词（content like） */
    private String keyword;
    private Long current = 1L;
    private Long size = 20L;
}