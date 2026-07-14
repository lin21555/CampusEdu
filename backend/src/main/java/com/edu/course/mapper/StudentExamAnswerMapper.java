package com.edu.course.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.edu.course.entity.StudentExamAnswer;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface StudentExamAnswerMapper extends BaseMapper<StudentExamAnswer> {

    /** 错题数（correct = 0） */
    @Select("SELECT COUNT(*) FROM student_exam_answer sea WHERE sea.deleted = 0 AND sea.correct = 0 " +
            "AND (#{userId} IS NULL OR sea.record_id IN (SELECT id FROM student_exam_record WHERE user_id = #{userId} AND deleted = 0))")
    Long countWrong(@Param("userId") Long userId);

    /** 答题总数 */
    @Select("SELECT COUNT(*) FROM student_exam_answer sea WHERE sea.deleted = 0 " +
            "AND (#{userId} IS NULL OR sea.record_id IN (SELECT id FROM student_exam_record WHERE user_id = #{userId} AND deleted = 0))")
    Long countAnswers(@Param("userId") Long userId);

    /** 错题按难度（question_bank.difficulty）分布，返回 [{name:'易', value:12}] */
    @Select("SELECT qb.difficulty AS difficulty, COUNT(*) AS cnt " +
            "FROM student_exam_answer sea " +
            "JOIN question_bank qb ON sea.question_id = qb.id " +
            "WHERE sea.deleted = 0 AND sea.correct = 0 AND qb.deleted = 0 " +
            "AND (#{userId} IS NULL OR sea.record_id IN (SELECT id FROM student_exam_record WHERE user_id = #{userId} AND deleted = 0)) " +
            "GROUP BY qb.difficulty ORDER BY qb.difficulty ASC")
    List<Map<String, Object>> wrongByDifficulty(@Param("userId") Long userId);

    /** 错题 TOP 题（按错题次数），返回 [{questionId, stem, cnt}] */
    @Select("SELECT sea.question_id AS question_id, qb.stem AS stem, COUNT(*) AS cnt " +
            "FROM student_exam_answer sea " +
            "JOIN question_bank qb ON sea.question_id = qb.id " +
            "WHERE sea.deleted = 0 AND sea.correct = 0 AND qb.deleted = 0 " +
            "AND (#{userId} IS NULL OR sea.record_id IN (SELECT id FROM student_exam_record WHERE user_id = #{userId} AND deleted = 0)) " +
            "GROUP BY sea.question_id, qb.stem ORDER BY cnt DESC LIMIT 10")
    List<Map<String, Object>> topWrongQuestions(@Param("userId") Long userId);
}