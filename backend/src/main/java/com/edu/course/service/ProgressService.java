package com.edu.course.service;

import com.edu.course.dto.ProgressReportRequest;
import com.edu.course.vo.ProgressVO;

/**
 * 学习进度服务
 * - Redis hash 缓存，30s 上报 + 落库
 * - 关闭页面前由前端 sendBeacon 强制落库
 */
public interface ProgressService {

    /** 上报一次进度（写 Redis + 必要时落库） */
    ProgressVO report(Long userId, ProgressReportRequest req);

    /** 拉取单个视频进度（先查 Redis，未命中查 DB） */
    ProgressVO get(Long userId, Long videoId);

    /** 强制落库（sendBeacon 兜底调用） */
    void flushToDb(Long userId, Long videoId);
}