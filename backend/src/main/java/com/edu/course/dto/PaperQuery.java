package com.edu.course.dto;

import lombok.Data;

@Data
public class PaperQuery {
    private Long current = 1L;
    private Long size = 10L;
    /** 试卷类型 CHAPTER/FORMAL */
    private String examType;
    private Long courseId;
    private Long chapterId;
    private String keyword;
}