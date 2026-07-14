package com.edu.course.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.edu.course.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 章节测试
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("chapter_exam")
public class ChapterExam extends BaseEntity {

    private Long courseId;
    private Long chapterId;
    private String title;
    private Integer durationMin;
    private Integer totalScore;
    private Integer passScore;
    /** 0=关闭 1=启用 */
    private Integer status;
}