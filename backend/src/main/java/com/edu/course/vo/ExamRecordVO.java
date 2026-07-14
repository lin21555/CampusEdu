package com.edu.course.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 答卷记录 VO（用于展示成绩/批改结果）
 */
@Data
public class ExamRecordVO {
    private Long id;
    private Long userId;
    private String examType;
    private Long examId;
    private String examTitle;
    private Long courseId;
    private String status;
    private Integer totalScore;
    private Integer userScore;
    private LocalDateTime startTime;
    private LocalDateTime submitTime;
    private LocalDateTime gradeTime;
    /** 答题明细（含每题正误、得分、答案、学生答案） */
    private List<ExamAnswerDetailVO> answers;
}