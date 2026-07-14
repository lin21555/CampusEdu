package com.edu.course.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 题目 VO
 */
@Data
public class QuestionVO {
    private Long id;
    private Long teacherId;
    private Long courseId;
    private Long chapterId;
    private String type;
    private Integer difficulty;
    private String stem;
    /** JSON 字符串 */
    private String options;
    private String answer;
    private String analysis;
    private Integer score;
    private LocalDateTime createTime;
}