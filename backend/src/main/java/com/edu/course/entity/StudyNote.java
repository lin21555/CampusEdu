package com.edu.course.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.edu.course.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 学习笔记实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("study_note")
public class StudyNote extends BaseEntity {

    private Long userId;
    private Long courseId;
    /** 可空；关联到具体视频 */
    private Long videoId;
    private String content;
}