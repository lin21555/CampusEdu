package com.edu.course.controller;

import com.edu.course.common.PageResult;
import com.edu.course.common.Result;
import com.edu.course.dto.QuestionQuery;
import com.edu.course.dto.QuestionSaveRequest;
import com.edu.course.service.QuestionBankService;
import com.edu.course.util.SecurityUtil;
import com.edu.course.vo.QuestionVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 教师题库管理
 */
@RestController
@RequestMapping("/api/teacher/question")
@PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
@RequiredArgsConstructor
public class TeacherQuestionController {

    private final QuestionBankService questionService;

    @GetMapping
    public Result<PageResult<QuestionVO>> page(QuestionQuery query) {
        return Result.success(questionService.page(query,
                SecurityUtil.currentUserId(), SecurityUtil.currentRole()));
    }

    @GetMapping("/{id}")
    public Result<QuestionVO> detail(@PathVariable Long id) {
        return Result.success(questionService.detail(id,
                SecurityUtil.currentUserId(), SecurityUtil.currentRole()));
    }

    @PostMapping
    public Result<QuestionVO> save(@Valid @RequestBody QuestionSaveRequest req) {
        return Result.success(questionService.save(req,
                SecurityUtil.currentUserId(), SecurityUtil.currentRole()));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        questionService.delete(id,
                SecurityUtil.currentUserId(), SecurityUtil.currentRole());
        return Result.success();
    }
}