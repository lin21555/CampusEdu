package com.edu.course.vo;

import lombok.Data;

/**
 * 单题答题明细 VO
 */
@Data
public class ExamAnswerDetailVO {
    private Long questionId;
    private String type;
    private String stem;
    private String options;
    private String userAnswer;
    private String correctAnswer;
    private Integer correct;     // 0=错 1=对 null=待批
    private Integer score;       // 得分
    private Integer fullScore;   // 满分
    private String analysis;
}