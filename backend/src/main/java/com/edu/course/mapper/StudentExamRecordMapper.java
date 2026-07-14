package com.edu.course.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.edu.course.entity.StudentExamRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface StudentExamRecordMapper extends BaseMapper<StudentExamRecord> {

    /** 平均分（已批改：status = 'GRADED'） */
    @Select("SELECT AVG(ser.user_score) FROM student_exam_record ser WHERE ser.deleted = 0 " +
            "AND ser.status = 'GRADED' " +
            "AND (#{userId} IS NULL OR ser.user_id = #{userId})")
    Double avgScore(@Param("userId") Long userId);

    /** 总答卷数 */
    @Select("SELECT COUNT(*) FROM student_exam_record ser WHERE ser.deleted = 0 " +
            "AND (#{userId} IS NULL OR ser.user_id = #{userId})")
    Long countRecords(@Param("userId") Long userId);

    /** 分数分布：按 0-59 / 60-69 / 70-79 / 80-89 / 90-100 分桶 */
    @Select("SELECT " +
            "  SUM(CASE WHEN ser.user_score >= 90 THEN 1 ELSE 0 END) AS s90, " +
            "  SUM(CASE WHEN ser.user_score >= 80 AND ser.user_score < 90 THEN 1 ELSE 0 END) AS s80, " +
            "  SUM(CASE WHEN ser.user_score >= 70 AND ser.user_score < 80 THEN 1 ELSE 0 END) AS s70, " +
            "  SUM(CASE WHEN ser.user_score >= 60 AND ser.user_score < 70 THEN 1 ELSE 0 END) AS s60, " +
            "  SUM(CASE WHEN ser.user_score < 60 THEN 1 ELSE 0 END) AS s0 " +
            "FROM student_exam_record ser WHERE ser.deleted = 0 " +
            "AND ser.status = 'GRADED' " +
            "AND (#{userId} IS NULL OR ser.user_id = #{userId})")
    Map<String, Object> scoreDistribution(@Param("userId") Long userId);
}