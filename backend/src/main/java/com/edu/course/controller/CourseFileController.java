package com.edu.course.controller;

import com.edu.course.common.Result;
import com.edu.course.service.CourseFileService;
import com.edu.course.util.SecurityUtil;
import com.edu.course.vo.FileVO;
import com.edu.course.vo.VideoVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 视频 / 课件接口
 * - 上传：教师 / 管理员
 * - 列表：登录用户可看（按角色过权限）
 * - 删除：教师自己的 / 管理员
 * - 下载计数：登录用户
 */
@Tag(name = "视频课件", description = "视频 / 课件上传、列表、下载")
@RestController
@RequestMapping("/api/course")
@RequiredArgsConstructor
public class CourseFileController {

    private final CourseFileService courseFileService;

    @Operation(summary = "上传视频")
    @PostMapping("/video/upload")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public Result<VideoVO> uploadVideo(@RequestPart("file") MultipartFile file,
                                       @RequestParam Long courseId,
                                       @RequestParam(required = false) Long chapterId,
                                       @RequestParam(required = false) String title,
                                       @RequestParam(required = false) Integer durationSec) throws Exception {
        return Result.success(courseFileService.uploadVideo(file, courseId, chapterId, title, durationSec));
    }

    @Operation(summary = "上传课件")
    @PostMapping("/file/upload")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public Result<FileVO> uploadFile(@RequestPart("file") MultipartFile file,
                                     @RequestParam Long courseId,
                                     @RequestParam(required = false) Long chapterId,
                                     @RequestParam(required = false) String title) throws Exception {
        return Result.success(courseFileService.uploadFile(file, courseId, chapterId, title));
    }

    @Operation(summary = "课程视频列表（含播放 URL）")
    @GetMapping("/{id}/videos")
    public Result<List<VideoVO>> videoList(@PathVariable Long id) {
        return Result.success(courseFileService.videoList(id,
                SecurityUtil.currentUserId(), SecurityUtil.currentRole()));
    }

    @Operation(summary = "课程课件列表（含下载 URL）")
    @GetMapping("/{id}/files")
    public Result<List<FileVO>> fileList(@PathVariable Long id) {
        return Result.success(courseFileService.fileList(id,
                SecurityUtil.currentUserId(), SecurityUtil.currentRole()));
    }

    @Operation(summary = "删除视频")
    @DeleteMapping("/video/{id}")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public Result<Void> deleteVideo(@PathVariable Long id) {
        courseFileService.deleteVideo(id, SecurityUtil.currentUserId(), SecurityUtil.currentRole());
        return Result.success();
    }

    @Operation(summary = "删除课件")
    @DeleteMapping("/file/{id}")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public Result<Void> deleteFile(@PathVariable Long id) {
        courseFileService.deleteFile(id, SecurityUtil.currentUserId(), SecurityUtil.currentRole());
        return Result.success();
    }

    @Operation(summary = "课件下载计数 +1")
    @PostMapping("/file/{id}/download")
    public Result<Void> incFileDownload(@PathVariable Long id) {
        courseFileService.incFileDownload(id);
        return Result.success();
    }
}
