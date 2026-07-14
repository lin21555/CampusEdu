package com.edu.course.dto;

import lombok.Data;

@Data
public class ExamAnswerItem {
    private Long questionId;
    /** 学生答案：单选 "A"、多选 "AB"、判断 "true/false"、简答 任意文本 */
    private String userAnswer;
}