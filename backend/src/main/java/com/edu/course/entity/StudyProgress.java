package com.edu.course.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.edu.course.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 学习进度实体
 * - (user_id, video_id) 唯一
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("study_progress")
public class StudyProgress extends BaseEntity {

    private Long userId;
    private Long videoId;
    /** 已观看秒数 */
    private Integer watchedSec;
    /** 视频总秒数（首次播放由前端上报） */
    private Integer durationSec;
    /** 0=未完成 1=完成 */
    private Integer finished;
    private LocalDateTime lastWatchTime;
}