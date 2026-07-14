package com.edu.course.dto;

import lombok.Data;

/**
 * 课程查询参数
 */
@Data
public class CourseQuery {

    private String keyword;
    private Long categoryId;
    private Long teacherId;
    private Integer status;
    private Long current = 1L;
    private Long size = 10L;
}
