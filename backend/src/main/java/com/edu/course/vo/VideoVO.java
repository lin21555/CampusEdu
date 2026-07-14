package com.edu.course.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 视频 VO（含播放 URL）
 * - playUrl 是 MinIO 预签名 URL（15 分钟有效）
 */
@Data
public class VideoVO {

    private Long id;
    private Long courseId;
    private Long chapterId;
    private String title;
    private Integer durationSec;
    private Long size;
    private Integer sort;
    private String playUrl;
    private LocalDateTime createTime;
}
