package com.edu.course.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.edu.course.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 试卷-题目关系
 * - examType: CHAPTER（章节测试）/ FORMAL（正式考试）
 * - examId: 对应 chapter_exam.id 或 formal_exam.id
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("exam_question")
public class ExamQuestion extends BaseEntity {

    private String examType;
    private Long examId;
    private Long questionId;
    /** 该题在该试卷中的分值 */
    private Integer score;
    /** 题目顺序 */
    private Integer orderNum;
}