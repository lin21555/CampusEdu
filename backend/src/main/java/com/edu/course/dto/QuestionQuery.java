package com.edu.course.dto;

import lombok.Data;

/**
 * 题库查询条件
 */
@Data
public class QuestionQuery {
    private Long current = 1L;
    private Long size = 10L;
    /** 课程 id */
    private Long courseId;
    /** 章节 id */
    private Long chapterId;
    /** 题型：SINGLE/MULTI/JUDGE/ESSAY */
    private String type;
    /** 难度 */
    private Integer difficulty;
    /** 关键词（题干模糊匹配） */
    private String keyword;
}