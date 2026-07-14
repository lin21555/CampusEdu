package com.edu.course.controller;

import com.edu.course.common.Result;
import com.edu.course.entity.CourseCategory;
import com.edu.course.service.CategoryService;
import com.edu.course.vo.CategoryTreeNodeVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 课程分类接口
 * - tree: 所有登录用户都能看
 * - add/update/delete/toggle: 仅管理员
 */
@Tag(name = "课程分类", description = "课程分类树 CRUD")
@RestController
@RequestMapping("/api/course/category")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @Operation(summary = "获取分类树")
    @GetMapping("/tree")
    public Result<List<CategoryTreeNodeVO>> tree() {
        return Result.success(categoryService.tree());
    }

    @Operation(summary = "新增分类")
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> add(@Valid @RequestBody CourseCategory category) {
        categoryService.add(category);
        return Result.success();
    }

    @Operation(summary = "更新分类")
    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> update(@Valid @RequestBody CourseCategory category) {
        categoryService.update(category);
        return Result.success();
    }

    @Operation(summary = "删除分类")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return Result.success();
    }

    @Operation(summary = "启用/禁用分类")
    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> toggleStatus(@PathVariable Long id, @RequestParam Integer status) {
        categoryService.toggleStatus(id, status);
        return Result.success();
    }
}
