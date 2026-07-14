package com.edu.course.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.edu.course.common.BizException;
import com.edu.course.dto.ProgressReportRequest;
import com.edu.course.entity.CourseVideo;
import com.edu.course.entity.StudyProgress;
import com.edu.course.mapper.CourseVideoMapper;
import com.edu.course.mapper.StudyProgressMapper;
import com.edu.course.service.ProgressService;
import com.edu.course.vo.ProgressVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/**
 * 学习进度服务实现
 * - Redis key: progress:{userId}:{videoId} -> "watchedSec|durationSec|finished"
 * - 上报时写 Redis；调用 flushToDb() 或定时任务落库
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProgressServiceImpl implements ProgressService {

    private final StudyProgressMapper progressMapper;
    private final CourseVideoMapper videoMapper;
    private final StringRedisTemplate redis;

    /** Redis key 过期时间：7 天（即使不刷库也不会永久占用） */
    private static final long REDIS_TTL_DAYS = 7L;
    /** 上报间隔阈值：超过这个时间没刷库就强制落一次 */
    private static final long FLUSH_THRESHOLD_SEC = 30L;

    @Override
    public ProgressVO report(Long userId, ProgressReportRequest req) {
        if (userId == null || req == null || req.getVideoId() == null || req.getWatchedSec() == null) {
            throw BizException.badRequest("参数缺失");
        }
        CourseVideo v = videoMapper.selectById(req.getVideoId());
        if (v == null) throw BizException.notFound("视频不存在");

        // 1. 写 Redis（hash-like: value=watchedSec|durationSec|finished）
        int duration = req.getDurationSec() != null && req.getDurationSec() > 0
                ? req.getDurationSec() : 0;
        int finished = (duration > 0 && req.getWatchedSec() >= duration * 0.95) ? 1 : 0;
        String value = req.getWatchedSec() + "|" + duration + "|" + finished;
        String key = redisKey(userId, req.getVideoId());
        redis.opsForValue().set(key, value, REDIS_TTL_DAYS, TimeUnit.DAYS);

        // 2. 距离上次落库超过阈值则顺便刷一次库（减少 Redis→MySQL 漂移）
        StudyProgress last = progressMapper.selectOne(
                new LambdaQueryWrapper<StudyProgress>()
                        .eq(StudyProgress::getUserId, userId)
                        .eq(StudyProgress::getVideoId, req.getVideoId()));
        boolean needFlush = last == null
                || last.getUpdateTime() == null
                || last.getUpdateTime().isBefore(LocalDateTime.now().minusSeconds(FLUSH_THRESHOLD_SEC));
        if (needFlush) {
            upsertToDb(userId, req.getVideoId(), req.getWatchedSec(), duration, finished);
        }

        ProgressVO vo = new ProgressVO();
        vo.setVideoId(req.getVideoId());
        vo.setCourseId(v.getCourseId());
        vo.setWatchedSec(req.getWatchedSec());
        vo.setDurationSec(duration);
        vo.setFinished(finished);
        vo.setLastWatchTime(LocalDateTime.now());
        return vo;
    }

    @Override
    public ProgressVO get(Long userId, Long videoId) {
        if (userId == null || videoId == null) return null;
        // 先查 Redis
        String key = redisKey(userId, videoId);
        String cache = redis.opsForValue().get(key);
        if (cache != null && !cache.isEmpty()) {
            String[] parts = cache.split("\\|");
            ProgressVO vo = new ProgressVO();
            vo.setVideoId(videoId);
            CourseVideo v = videoMapper.selectById(videoId);
            if (v != null) vo.setCourseId(v.getCourseId());
            vo.setWatchedSec(safeInt(parts, 0));
            vo.setDurationSec(safeInt(parts, 1));
            vo.setFinished(safeInt(parts, 2));
            vo.setLastWatchTime(LocalDateTime.now());
            return vo;
        }
        // 回源
        StudyProgress sp = progressMapper.selectOne(
                new LambdaQueryWrapper<StudyProgress>()
                        .eq(StudyProgress::getUserId, userId)
                        .eq(StudyProgress::getVideoId, videoId));
        if (sp == null) {
            ProgressVO vo = new ProgressVO();
            vo.setVideoId(videoId);
            CourseVideo v = videoMapper.selectById(videoId);
            if (v != null) vo.setCourseId(v.getCourseId());
            vo.setWatchedSec(0);
            vo.setDurationSec(0);
            vo.setFinished(0);
            return vo;
        }
        ProgressVO vo = new ProgressVO();
        vo.setVideoId(videoId);
        vo.setCourseId(sp.getVideoId() != null ? videoMapper.selectById(videoId).getCourseId() : null);
        vo.setWatchedSec(sp.getWatchedSec());
        vo.setDurationSec(sp.getDurationSec());
        vo.setFinished(sp.getFinished());
        vo.setLastWatchTime(sp.getLastWatchTime());
        // 回写 Redis，加速下次查询
        String value = sp.getWatchedSec() + "|" + sp.getDurationSec() + "|" + sp.getFinished();
        redis.opsForValue().set(key, value, REDIS_TTL_DAYS, TimeUnit.DAYS);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void flushToDb(Long userId, Long videoId) {
        if (userId == null || videoId == null) return;
        String key = redisKey(userId, videoId);
        String cache = redis.opsForValue().get(key);
        if (cache == null) return;
        String[] parts = cache.split("\\|");
        int watched = safeInt(parts, 0);
        int duration = safeInt(parts, 1);
        int finished = safeInt(parts, 2);
        upsertToDb(userId, videoId, watched, duration, finished);
    }

    /** 同步写库 */
    private void upsertToDb(Long userId, Long videoId, int watched, int duration, int finished) {
        StudyProgress sp = progressMapper.selectOne(
                new LambdaQueryWrapper<StudyProgress>()
                        .eq(StudyProgress::getUserId, userId)
                        .eq(StudyProgress::getVideoId, videoId));
        LocalDateTime now = LocalDateTime.now();
        if (sp == null) {
            sp = new StudyProgress();
            sp.setUserId(userId);
            sp.setVideoId(videoId);
            sp.setWatchedSec(watched);
            sp.setDurationSec(duration);
            sp.setFinished(finished);
            sp.setLastWatchTime(now);
            sp.setCreateTime(now);
            sp.setUpdateTime(now);
            sp.setDeleted(0);
            progressMapper.insert(sp);
        } else {
            // 取较大值，避免前端上报时间错乱导致回退
            int oldWatched = sp.getWatchedSec() == null ? 0 : sp.getWatchedSec();
            int newWatched = Math.max(oldWatched, watched);
            int oldDur = sp.getDurationSec() == null ? 0 : sp.getDurationSec();
            int newDur = Math.max(oldDur, duration);
            int newFinished = (newDur > 0 && newWatched >= newDur * 0.95) ? 1 : (finished == 1 ? 1 : (sp.getFinished() == null ? 0 : sp.getFinished()));
            sp.setWatchedSec(newWatched);
            sp.setDurationSec(newDur);
            sp.setFinished(newFinished);
            sp.setLastWatchTime(now);
            sp.setUpdateTime(now);
            progressMapper.updateById(sp);
        }
    }

    private String redisKey(Long userId, Long videoId) {
        return "progress:" + userId + ":" + videoId;
    }

    private int safeInt(String[] parts, int idx) {
        if (parts == null || parts.length <= idx) return 0;
        try { return Integer.parseInt(parts[idx]); } catch (Exception e) { return 0; }
    }
}