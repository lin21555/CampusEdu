package com.edu.course.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 错题 VO
 */
@Data
public class WrongQuestionVO {
    private Long recordId;
    private String examType;
    private Long examId;
    private String examTitle;
    private LocalDateTime submitTime;
    private Long questionId;
    private String type;
    private Integer difficulty;
    private String stem;
    private String options;
    private String userAnswer;
    private String correctAnswer;
    private String analysis;
    private Integer score;
    private Integer fullScore;
}