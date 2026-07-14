package com.edu.course.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.edu.course.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 答卷记录
 * - examType: CHAPTER / FORMAL
 * - status: ONGOING / SUBMITTED / GRADED
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("student_exam_record")
public class StudentExamRecord extends BaseEntity {

    private Long userId;
    private String examType;
    private Long examId;
    private String examTitle;
    private String status;
    private Integer totalScore;
    private Integer userScore;
    private LocalDateTime startTime;
    private LocalDateTime submitTime;
    private LocalDateTime gradeTime;
}