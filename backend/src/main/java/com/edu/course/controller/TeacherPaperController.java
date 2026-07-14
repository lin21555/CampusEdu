package com.edu.course.controller;

import com.edu.course.common.PageResult;
import com.edu.course.common.Result;
import com.edu.course.dto.PaperQuery;
import com.edu.course.dto.PaperSaveRequest;
import com.edu.course.service.PaperService;
import com.edu.course.util.SecurityUtil;
import com.edu.course.vo.PaperVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 教师试卷管理（章节测试 / 正式考试）
 */
@RestController
@RequestMapping("/api/teacher/paper")
@PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
@RequiredArgsConstructor
public class TeacherPaperController {

    private final PaperService paperService;

    @GetMapping
    public Result<PageResult<PaperVO>> page(PaperQuery query) {
        return Result.success(paperService.page(query,
                SecurityUtil.currentUserId(), SecurityUtil.currentRole()));
    }

    @GetMapping("/{examType}/{id}")
    public Result<PaperVO> detail(@PathVariable String examType, @PathVariable Long id) {
        return Result.success(paperService.detail(examType, id,
                SecurityUtil.currentUserId(), SecurityUtil.currentRole()));
    }

    @PostMapping
    public Result<PaperVO> save(@Valid @RequestBody PaperSaveRequest req) {
        return Result.success(paperService.save(req,
                SecurityUtil.currentUserId(), SecurityUtil.currentRole()));
    }

    @DeleteMapping("/{examType}/{id}")
    public Result<Void> delete(@PathVariable String examType, @PathVariable Long id) {
        paperService.delete(examType, id,
                SecurityUtil.currentUserId(), SecurityUtil.currentRole());
        return Result.success();
    }
}