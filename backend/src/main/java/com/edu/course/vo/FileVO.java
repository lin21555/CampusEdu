package com.edu.course.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 课件 VO（含下载 URL）
 * - downloadUrl 是 MinIO 预签名 URL（15 分钟有效）
 */
@Data
public class FileVO {

    private Long id;
    private Long courseId;
    private Long chapterId;
    private String title;
    private String fileType;
    private Long size;
    private Integer downloadCount;
    private String downloadUrl;
    private LocalDateTime createTime;
}
