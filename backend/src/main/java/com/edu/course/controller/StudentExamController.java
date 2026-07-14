package com.edu.course.controller;

import com.edu.course.common.PageResult;
import com.edu.course.common.Result;
import com.edu.course.dto.ExamSubmitRequest;
import com.edu.course.service.ExamService;
import com.edu.course.util.SecurityUtil;
import com.edu.course.vo.ExamAvailableVO;
import com.edu.course.vo.ExamRecordVO;
import com.edu.course.vo.PaperVO;
import com.edu.course.vo.WrongQuestionVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 学生考试接口
 */
@RestController
@RequestMapping("/api/exam")
@PreAuthorize("hasRole('STUDENT')")
@RequiredArgsConstructor
public class StudentExamController {

    private final ExamService examService;

    /** 我可以参加的考试 */
    @GetMapping("/available")
    public Result<List<ExamAvailableVO>> available() {
        return Result.success(examService.available(SecurityUtil.currentUserId()));
    }

    /** 开始考试（生成 ONGOING 答卷） */
    @PostMapping("/start")
    public Result<ExamRecordVO> start(@RequestParam String examType, @RequestParam Long examId) {
        return Result.success(examService.start(examType, examId, SecurityUtil.currentUserId()));
    }

    /** 拉取试卷 + 自己的答题（无正确答案） */
    @GetMapping("/record/{recordId}/paper")
    public Result<PaperVO> paper(@PathVariable Long recordId) {
        ExamRecordVO r = examService.myRecord(recordId, SecurityUtil.currentUserId());
        return Result.success(examService.getPaperForStudent(r.getExamType(), recordId, SecurityUtil.currentUserId()));
    }

    /** 提交答卷 + 自动判分 */
    @PostMapping("/record/{recordId}/submit")
    public Result<ExamRecordVO> submit(@PathVariable Long recordId, @Valid @RequestBody ExamSubmitRequest req) {
        return Result.success(examService.submit(recordId, req, SecurityUtil.currentUserId()));
    }

    /** 答卷详情（含正误与解析） */
    @GetMapping("/record/{recordId}")
    public Result<ExamRecordVO> record(@PathVariable Long recordId) {
        return Result.success(examService.myRecord(recordId, SecurityUtil.currentUserId()));
    }

    /** 我的考试历史 */
    @GetMapping("/record")
    public Result<PageResult<ExamRecordVO>> records(@RequestParam(defaultValue = "1") Long current,
                                                    @RequestParam(defaultValue = "10") Long size) {
        return Result.success(examService.myRecords(current, size, SecurityUtil.currentUserId()));
    }

    /** 错题本 */
    @GetMapping("/wrong-book")
    public Result<List<WrongQuestionVO>> wrongBook() {
        return Result.success(examService.wrongBook(SecurityUtil.currentUserId()));
    }
}