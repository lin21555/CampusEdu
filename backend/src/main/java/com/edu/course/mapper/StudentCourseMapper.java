package com.edu.course.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.edu.course.entity.StudentCourse;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

@Mapper
public interface StudentCourseMapper extends BaseMapper<StudentCourse> {

    /** 物理查询（含已软删的记录，用于复活） */
    @Select("SELECT * FROM student_course WHERE user_id = #{userId} AND course_id = #{courseId} LIMIT 1")
    StudentCourse selectAny(Long userId, Long courseId);

    /** 物理复活（绕过 @TableLogic） */
    @Update("UPDATE student_course SET deleted = 0, finished = 0, update_time = NOW() WHERE id = #{id}")
    int revive(Long id);

    /** 总选课数（含本人教师课程过滤） */
    @Select("SELECT COUNT(*) FROM student_course sc " +
            "WHERE sc.deleted = 0 " +
            "AND (#{teacherId} IS NULL OR sc.course_id IN (SELECT id FROM course WHERE teacher_id = #{teacherId} AND deleted = 0))")
    Long countEnrollments(@Param("teacherId") Long teacherId);

    /** 已完成选课数 */
    @Select("SELECT COUNT(*) FROM student_course sc " +
            "WHERE sc.deleted = 0 AND sc.finished = 1 " +
            "AND (#{teacherId} IS NULL OR sc.course_id IN (SELECT id FROM course WHERE teacher_id = #{teacherId} AND deleted = 0))")
    Long countFinishedEnrollments(@Param("teacherId") Long teacherId);

    /** 最近 N 天每日选课数（按 create_time 日期分组） */
    @Select("SELECT DATE_FORMAT(sc.create_time, '%Y-%m-%d') AS day, COUNT(*) AS cnt " +
            "FROM student_course sc " +
            "WHERE sc.deleted = 0 AND sc.create_time >= DATE_SUB(CURDATE(), INTERVAL #{days} DAY) " +
            "AND (#{teacherId} IS NULL OR sc.course_id IN (SELECT id FROM course WHERE teacher_id = #{teacherId} AND deleted = 0)) " +
            "GROUP BY day ORDER BY day ASC")
    List<Map<String, Object>> dailyEnrollments(@Param("teacherId") Long teacherId, @Param("days") int days);

    /** 每门课程的选课数（柱状图用），返回 [{title, cnt}] */
    @Select("SELECT c.id AS course_id, c.title AS title, COUNT(sc.id) AS cnt " +
            "FROM course c LEFT JOIN student_course sc ON sc.course_id = c.id AND sc.deleted = 0 " +
            "WHERE c.deleted = 0 " +
            "AND (#{teacherId} IS NULL OR c.teacher_id = #{teacherId}) " +
            "GROUP BY c.id, c.title ORDER BY cnt DESC LIMIT 10")
    List<Map<String, Object>> enrollmentsPerCourse(@Param("teacherId") Long teacherId);
}