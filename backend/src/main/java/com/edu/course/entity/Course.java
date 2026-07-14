package com.edu.course.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.edu.course.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 课程主表
 * - 状态：0=下架 1=上架 2=审核中
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("course")
public class Course extends BaseEntity {

    private Long categoryId;
    private Long teacherId;
    private String title;
    private String description;
    private String cover;
    private BigDecimal price;
    private Integer durationSec;
    private Integer chapterCount;
    /** 0=下架 1=上架 2=审核中 */
    private Integer status;
}
