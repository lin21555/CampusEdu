package com.edu.course.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.edu.course.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 选课记录实体
 * - 一个学生一门课程一条记录（uk_user_course 防重复）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("student_course")
public class StudentCourse extends BaseEntity {

    private Long userId;
    private Long courseId;
    /** 0=学习中 1=已完成 */
    private Integer finished;
}