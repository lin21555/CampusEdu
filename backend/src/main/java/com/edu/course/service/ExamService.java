package com.edu.course.service;

import com.edu.course.common.PageResult;
import com.edu.course.dto.ExamSubmitRequest;
import com.edu.course.vo.ExamAvailableVO;
import com.edu.course.vo.ExamRecordVO;
import com.edu.course.vo.PaperVO;

public interface ExamService {
    /** 学生侧：列出可参加的考试（已选课的课程的启用试卷） */
    java.util.List<ExamAvailableVO> available(Long userId);

    /** 学生开始考试（生成答卷记录） */
    ExamRecordVO start(String examType, Long examId, Long userId);

    /** 学生拿答卷详情（包含题目、无答案） */
    PaperVO getPaperForStudent(String examType, Long recordId, Long userId);

    /** 提交答卷 + 自动判分 */
    ExamRecordVO submit(Long recordId, ExamSubmitRequest req, Long userId);

    /** 学生查看自己的成绩 */
    ExamRecordVO myRecord(Long recordId, Long userId);

    /** 学生历史记录（分页） */
    PageResult<ExamRecordVO> myRecords(Long current, Long size, Long userId);

    /** 教师批改主观题（ESSAY） */
    ExamRecordVO grade(Long recordId, java.util.List<com.edu.course.dto.ExamAnswerItem> grades, Long userId, String role);

    /** 教师查看答卷（按课程归属校验权限） */
    ExamRecordVO teacherViewRecord(Long recordId, Long userId, String role);

    /** 教师查看班级成绩（按 examId + examType） */
    PageResult<ExamRecordVO> classRecords(String examType, Long examId, Long current, Long size, Long userId, String role);

    /** 学生错题本：所有答错过的题（含正确答案与解析） */
    java.util.List<com.edu.course.vo.WrongQuestionVO> wrongBook(Long userId);
}