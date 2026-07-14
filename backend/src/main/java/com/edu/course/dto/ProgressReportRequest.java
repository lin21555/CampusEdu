package com.edu.course.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 进度上报请求
 * - 前端每 30s 或切视频前上报一次
 */
@Data
public class ProgressReportRequest {

    @NotNull
    private Long videoId;

    /** 已观看秒数（>=0） */
    @NotNull
    private Integer watchedSec;

    /** 视频总秒数（首次播放时回填，后续可省） */
    private Integer durationSec;
}