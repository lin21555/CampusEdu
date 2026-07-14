package com.edu.course.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.edu.course.entity.StudyProgress;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface StudyProgressMapper extends BaseMapper<StudyProgress> {

    /** 最近 N 天每日活跃学习人数（按 lastWatchTime 日期去重 user_id） */
    @Select("SELECT DATE_FORMAT(sp.last_watch_time, '%Y-%m-%d') AS day, " +
            "COUNT(DISTINCT sp.user_id) AS cnt " +
            "FROM study_progress sp " +
            "WHERE sp.deleted = 0 AND sp.last_watch_time IS NOT NULL " +
            "AND sp.last_watch_time >= DATE_SUB(CURDATE(), INTERVAL #{days} DAY) " +
            "AND (#{teacherId} IS NULL OR sp.video_id IN (" +
            "  SELECT cv.id FROM course_video cv JOIN course c ON cv.course_id = c.id " +
            "  WHERE c.teacher_id = #{teacherId} AND c.deleted = 0 AND cv.deleted = 0)) " +
            "AND (#{userId} IS NULL OR sp.user_id = #{userId}) " +
            "GROUP BY day ORDER BY day ASC")
    List<Map<String, Object>> dailyActiveLearners(@Param("teacherId") Long teacherId,
                                                 @Param("userId") Long userId,
                                                 @Param("days") int days);

    /** 已完成视频数（finished = 1） */
    @Select("SELECT COUNT(*) FROM study_progress sp WHERE sp.deleted = 0 AND sp.finished = 1 " +
            "AND (#{userId} IS NULL OR sp.user_id = #{userId})")
    Long countFinishedVideos(@Param("userId") Long userId);
}