package com.edu.course.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学生侧"可参加的考试"列表 VO
 */
@Data
public class ExamAvailableVO {
    private Long id;
    private String examType;       // CHAPTER / FORMAL
    private Long courseId;
    private String courseTitle;
    private String title;
    private Integer durationMin;
    private Integer totalScore;
    private Integer passScore;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer status;
    /** 学生是否已经参加过（最近一次记录 id，未参加为 null） */
    private Long latestRecordId;
    /** 最近一次状态 ONGOING/SUBMITTED/GRADED */
    private String latestStatus;
    /** 最近得分（已批改才有） */
    private Integer latestScore;
}