package com.edu.course.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.edu.course.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 课件实体
 * - 存 MinIO，DB 只存 object key
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("course_file")
public class CourseFile extends BaseEntity {

    private Long courseId;
    private Long chapterId;
    private String title;
    private String fileKey;
    /** pdf/doc/ppt/xls 等 */
    private String fileType;
    private Long size;
    private Integer downloadCount;
}
