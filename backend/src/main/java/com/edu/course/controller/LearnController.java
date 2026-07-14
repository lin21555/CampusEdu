package com.edu.course.controller;

import com.edu.course.common.PageResult;
import com.edu.course.common.Result;
import com.edu.course.dto.NoteQuery;
import com.edu.course.dto.NoteSaveRequest;
import com.edu.course.dto.ProgressReportRequest;
import com.edu.course.service.LearnService;
import com.edu.course.service.NoteService;
import com.edu.course.service.ProgressService;
import com.edu.course.util.SecurityUtil;
import com.edu.course.vo.EnrolledCourseVO;
import com.edu.course.vo.NoteVO;
import com.edu.course.vo.ProgressVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 学习域 controller
 * - 学生选课 / 我的学习
 * - 学习进度上报与查询
 * - 学习笔记 CRUD
 */
@RestController
@RequestMapping("/api/learn")
@RequiredArgsConstructor
public class LearnController {

    private final LearnService learnService;
    private final ProgressService progressService;
    private final NoteService noteService;

    // ============ 选课 ============

    /** 学生选课 */
    @PostMapping("/enroll")
    public Result<Void> enroll(@RequestParam Long courseId) {
        Long userId = SecurityUtil.currentUserId();
        learnService.enroll(userId, courseId);
        return Result.success();
    }

    /** 取消选课 */
    @DeleteMapping("/enroll/{courseId}")
    public Result<Void> unenroll(@PathVariable Long courseId) {
        Long userId = SecurityUtil.currentUserId();
        learnService.unenroll(userId, courseId);
        return Result.success();
    }

    /** 是否已选课 */
    @GetMapping("/enrolled/{courseId}")
    public Result<Boolean> isEnrolled(@PathVariable Long courseId) {
        Long userId = SecurityUtil.currentUserId();
        return Result.success(learnService.isEnrolled(userId, courseId));
    }

    /** 我的选课列表（含进度） */
    @GetMapping("/my-courses")
    public Result<List<EnrolledCourseVO>> myCourses() {
        Long userId = SecurityUtil.currentUserId();
        return Result.success(learnService.myCourses(userId));
    }

    // ============ 学习进度 ============

    /** 上报进度（30s 一次） */
    @PostMapping("/progress")
    public Result<ProgressVO> reportProgress(@Valid @RequestBody ProgressReportRequest req) {
        Long userId = SecurityUtil.currentUserId();
        return Result.success(progressService.report(userId, req));
    }

    /** 拉取单个视频进度 */
    @GetMapping("/progress/{videoId}")
    public Result<ProgressVO> getProgress(@PathVariable Long videoId) {
        Long userId = SecurityUtil.currentUserId();
        return Result.success(progressService.get(userId, videoId));
    }

    /** 强制落库（sendBeacon 兜底） */
    @PostMapping("/progress/flush")
    public Result<Void> flush(@RequestParam Long videoId, @RequestParam Integer watchedSec,
                              @RequestParam(required = false) Integer durationSec) {
        Long userId = SecurityUtil.currentUserId();
        ProgressReportRequest r = new ProgressReportRequest();
        r.setVideoId(videoId);
        r.setWatchedSec(watchedSec);
        r.setDurationSec(durationSec);
        progressService.report(userId, r);
        progressService.flushToDb(userId, videoId);
        return Result.success();
    }

    // ============ 笔记 ============

    /** 新增/修改笔记 */
    @PostMapping("/note")
    public Result<NoteVO> saveNote(@Valid @RequestBody NoteSaveRequest req) {
        Long userId = SecurityUtil.currentUserId();
        return Result.success(noteService.save(req, userId));
    }

    /** 删除笔记 */
    @DeleteMapping("/note/{id}")
    public Result<Void> deleteNote(@PathVariable Long id) {
        Long userId = SecurityUtil.currentUserId();
        noteService.delete(id, userId);
        return Result.success();
    }

    /** 笔记详情 */
    @GetMapping("/note/{id}")
    public Result<NoteVO> noteDetail(@PathVariable Long id) {
        Long userId = SecurityUtil.currentUserId();
        return Result.success(noteService.detail(id, userId));
    }

    /** 分页查询笔记 */
    @GetMapping("/note")
    public Result<PageResult<NoteVO>> notePage(NoteQuery query) {
        Long userId = SecurityUtil.currentUserId();
        return Result.success(noteService.page(query, userId));
    }
}