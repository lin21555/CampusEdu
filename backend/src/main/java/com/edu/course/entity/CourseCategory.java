package com.edu.course.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.edu.course.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 课程分类实体（自引用树形）
 * - parent_id = 0 表示一级分类
 * - 禁用不删除（status=0 保留数据完整性）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("course_category")
public class CourseCategory extends BaseEntity {

    /** 父分类 id，0=一级 */
    private Long parentId;
    /** 分类名 */
    private String name;
    /** 排序（升序） */
    private Integer sort;
    /** 0=禁用 1=启用 */
    private Integer status;
}
