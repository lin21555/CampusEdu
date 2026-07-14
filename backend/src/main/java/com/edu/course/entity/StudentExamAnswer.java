package com.edu.course.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.edu.course.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 答卷明细
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("student_exam_answer")
public class StudentExamAnswer extends BaseEntity {

    private Long recordId;
    private Long questionId;
    private String userAnswer;
    /** 0=错 1=对，NULL=待批改 */
    private Integer correct;
    private Integer score;
}