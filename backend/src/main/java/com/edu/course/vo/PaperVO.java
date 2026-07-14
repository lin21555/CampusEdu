package com.edu.course.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 试卷 VO（章节测试 / 正式考试）
 */
@Data
public class PaperVO {
    private Long id;
    private String examType;
    private Long courseId;
    private Long chapterId;
    private String title;
    private Integer durationMin;
    private Integer totalScore;
    private Integer passScore;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer status;
    /** 试卷包含的题目列表（教师编辑时返回） */
    private List<QuestionVO> questions;
    private LocalDateTime createTime;
}