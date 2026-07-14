package com.edu.course.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.edu.course.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 章节实体
 * - 自引用树形（parent_id=0 为顶级）
 * - 阶段 1 限定最多 2 级
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("course_chapter")
public class CourseChapter extends BaseEntity {

    private Long courseId;
    private Long parentId;
    private String title;
    private Integer sort;
}
