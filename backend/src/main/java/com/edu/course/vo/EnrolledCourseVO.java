package com.edu.course.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学生已选课程 VO
 */
@Data
public class EnrolledCourseVO {
    private Long enrollId;
    private Long courseId;
    private String title;
    private String cover;
    private Long teacherId;
    private String teacherName;
    private String categoryName;
    private Integer chapterCount;
    private Integer videoCount;
    private Integer finishedVideoCount;
    /** 0=学习中 1=已完成 */
    private Integer finished;
    private LocalDateTime enrollTime;
    /** 进度百分比 0-100 */
    private Integer progressPercent;
}