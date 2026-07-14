package com.edu.course.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学习进度 VO
 */
@Data
public class ProgressVO {
    private Long videoId;
    private Long courseId;
    private Integer watchedSec;
    private Integer durationSec;
    private Integer finished;
    private LocalDateTime lastWatchTime;
}