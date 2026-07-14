package com.edu.course.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 课程 VO
 * - 含分类名、教师名、章节数（联表查询结果）
 */
@Data
public class CourseVO {

    private Long id;
    private Long categoryId;
    private String categoryName;
    private Long teacherId;
    private String teacherName;
    private String title;
    private String description;
    private String cover;
    private BigDecimal price;
    private Integer durationSec;
    private Integer chapterCount;
    private Integer status;
    private String statusName;
    private Integer enrollCount;
    private LocalDateTime createTime;
}
