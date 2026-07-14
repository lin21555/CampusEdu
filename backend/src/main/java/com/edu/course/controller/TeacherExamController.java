package com.edu.course.controller;

import com.edu.course.common.PageResult;
import com.edu.course.common.Result;
import com.edu.course.dto.ExamAnswerItem;
import com.edu.course.service.ExamService;
import com.edu.course.util.SecurityUtil;
import com.edu.course.vo.ExamRecordVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 教师考试管理：批改主观题 + 查看班级成绩
 */
@RestController
@RequestMapping("/api/teacher/exam")
@PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
@RequiredArgsConstructor
public class TeacherExamController {

    private final ExamService examService;

    /** 班级答卷列表 */
    @GetMapping("/class-records")
    public Result<PageResult<ExamRecordVO>> classRecords(
            @RequestParam String examType,
            @RequestParam Long examId,
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "20") Long size) {
        return Result.success(examService.classRecords(examType, examId, current, size,
                SecurityUtil.currentUserId(), SecurityUtil.currentRole()));
    }

    /** 答卷详情（教师视角） */
    @GetMapping("/record/{recordId}")
    public Result<ExamRecordVO> record(@PathVariable Long recordId) {
        return Result.success(examService.teacherViewRecord(recordId,
                SecurityUtil.currentUserId(), SecurityUtil.currentRole()));
    }

    /** 批改：questionId -> score(字符串数字) */
    @PostMapping("/record/{recordId}/grade")
    public Result<ExamRecordVO> grade(@PathVariable Long recordId,
                                      @RequestBody List<ExamAnswerItem> grades) {
        return Result.success(examService.grade(recordId, grades,
                SecurityUtil.currentUserId(), SecurityUtil.currentRole()));
    }
}