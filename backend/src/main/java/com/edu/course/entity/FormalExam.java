package com.edu.course.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.edu.course.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 正式考试
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("formal_exam")
public class FormalExam extends BaseEntity {

    private Long courseId;
    private String title;
    private Integer durationMin;
    private Integer totalScore;
    private Integer passScore;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    /** 0=关闭 1=启用 */
    private Integer status;
}