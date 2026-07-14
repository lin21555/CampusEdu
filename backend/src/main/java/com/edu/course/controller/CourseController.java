package com.edu.course.controller;

import com.edu.course.common.PageResult;
import com.edu.course.common.Result;
import com.edu.course.dto.ChapterSaveRequest;
import com.edu.course.dto.CourseQuery;
import com.edu.course.entity.Course;
import com.edu.course.service.CourseService;
import com.edu.course.util.SecurityUtil;
import com.edu.course.vo.ChapterVO;
import com.edu.course.vo.CourseVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 课程接口
 * - 教师：管理自己的课程（CRUD + 上下架 + 章节）
 * - 管理员：管理所有课程
 * - 学生：只读（按状态 1=上架）
 */
@Tag(name = "课程", description = "课程 CRUD、上下架、章节")
@RestController
@RequestMapping("/api/course")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    @Operation(summary = "分页查询课程")
    @GetMapping
    public Result<PageResult<CourseVO>> page(CourseQuery query) {
        return Result.success(courseService.page(query));
    }

    @Operation(summary = "课程详情")
    @GetMapping("/{id}")
    public Result<CourseVO> detail(@PathVariable Long id) {
        return Result.success(courseService.detail(id));
    }

    @Operation(summary = "教师新增课程")
    @PostMapping
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public Result<Void> add(@Valid @RequestBody Course course) {
        course.setTeacherId(SecurityUtil.currentUserId());
        courseService.add(course);
        return Result.success();
    }

    @Operation(summary = "更新课程")
    @PutMapping
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public Result<Void> update(@Valid @RequestBody Course course) {
        // 权限校验
        CourseVO detail = courseService.detail(course.getId());
        if (!"ADMIN".equals(SecurityUtil.currentRole())
                && !detail.getTeacherId().equals(SecurityUtil.currentUserId())) {
            throw com.edu.course.common.BizException.forbidden("无权修改该课程");
        }
        courseService.update(course);
        return Result.success();
    }

    @Operation(summary = "删除课程")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public Result<Void> delete(@PathVariable Long id) {
        courseService.delete(id, SecurityUtil.currentUserId(), SecurityUtil.currentRole());
        return Result.success();
    }

    @Operation(summary = "上下架")
    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status) {
        courseService.changeStatus(id, status, SecurityUtil.currentUserId(), SecurityUtil.currentRole());
        return Result.success();
    }

    @Operation(summary = "教师端：我的课程")
    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public Result<List<CourseVO>> myCourses() {
        return Result.success(courseService.myCourses(SecurityUtil.currentUserId()));
    }

    @Operation(summary = "课程章节树")
    @GetMapping("/{id}/chapters")
    public Result<List<ChapterVO>> chapterTree(@PathVariable Long id) {
        return Result.success(courseService.chapterTree(id));
    }

    @Operation(summary = "新增 / 更新章节")
    @PostMapping("/chapter")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public Result<Void> saveChapter(@RequestBody ChapterSaveRequest req) {
        // 章节也做权限校验
        CourseVO detail = courseService.detail(req.getCourseId());
        if (!"ADMIN".equals(SecurityUtil.currentRole())
                && !detail.getTeacherId().equals(SecurityUtil.currentUserId())) {
            throw com.edu.course.common.BizException.forbidden("无权操作该课程的章节");
        }
        courseService.saveChapter(req.getId(), req.getCourseId(), req.getParentId(), req.getTitle(), req.getSort());
        return Result.success();
    }

    @Operation(summary = "删除章节")
    @DeleteMapping("/chapter/{id}")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public Result<Void> deleteChapter(@PathVariable Long id) {
        courseService.deleteChapter(id);
        return Result.success();
    }
}
