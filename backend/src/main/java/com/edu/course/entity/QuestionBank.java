package com.edu.course.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.edu.course.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 题库
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("question_bank")
public class QuestionBank extends BaseEntity {

    private Long teacherId;
    private Long courseId;
    /** 章节 id，可空 */
    private Long chapterId;
    /** SINGLE 单选 / MULTI 多选 / JUDGE 判断 / ESSAY 简答 */
    private String type;
    /** 1=易 2=中 3=难 */
    private Integer difficulty;
    /** 题干 */
    private String stem;
    /** 选项 JSON：{"A":"...","B":"..."} */
    private String options;
    /** 客观题存字母串（如 "A" 或 "AB"）；简答存参考答案 */
    private String answer;
    /** 解析 */
    private String analysis;
    /** 默认分值（被试卷引用时也可独立打分） */
    private Integer score;
}