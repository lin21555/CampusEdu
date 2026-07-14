package com.edu.course.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.edu.course.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 视频实体
 * - 视频文件存 MinIO，DB 只存 object key
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("course_video")
public class CourseVideo extends BaseEntity {

    private Long courseId;
    private Long chapterId;
    private String title;
    /** MinIO 对象 key */
    private String videoKey;
    private Integer durationSec;
    private Long size;
    private Integer sort;
}
