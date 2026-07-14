package com.edu.course.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.edu.course.common.BizException;
import com.edu.course.entity.CourseCategory;
import com.edu.course.mapper.CourseCategoryMapper;
import com.edu.course.service.CategoryService;
import com.edu.course.vo.CategoryTreeNodeVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 课程分类服务实现
 */
@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CourseCategoryMapper categoryMapper;

    @Override
    public List<CategoryTreeNodeVO> tree() {
        // 1. 查所有未删除的分类
        List<CourseCategory> all = categoryMapper.selectList(
                new LambdaQueryWrapper<CourseCategory>()
                        .orderByAsc(CourseCategory::getSort)
                        .orderByAsc(CourseCategory::getId));
        // 2. 转 VO
        Map<Long, CategoryTreeNodeVO> map = all.stream().collect(Collectors.toMap(
                CourseCategory::getId,
                c -> {
                    CategoryTreeNodeVO v = new CategoryTreeNodeVO();
                    v.setId(c.getId());
                    v.setParentId(c.getParentId());
                    v.setName(c.getName());
                    v.setSort(c.getSort());
                    v.setStatus(c.getStatus());
                    return v;
                }
        ));
        // 3. 拼树
        List<CategoryTreeNodeVO> roots = new ArrayList<>();
        for (CourseCategory c : all) {
            CategoryTreeNodeVO node = map.get(c.getId());
            if (c.getParentId() == null || c.getParentId() == 0L) {
                roots.add(node);
            } else {
                CategoryTreeNodeVO parent = map.get(c.getParentId());
                if (parent != null) {
                    parent.getChildren().add(node);
                } else {
                    // 孤儿节点（父被删了）也作为根
                    roots.add(node);
                }
            }
        }
        // 4. 排序
        roots.sort(Comparator.comparing(CategoryTreeNodeVO::getSort, Comparator.nullsLast(Comparator.naturalOrder())));
        return roots;
    }

    @Override
    public void add(CourseCategory category) {
        if (category.getName() == null || category.getName().isBlank()) {
            throw BizException.badRequest("分类名不能为空");
        }
        if (category.getParentId() == null) category.setParentId(0L);
        if (category.getParentId() != 0L) {
            // 父分类必须存在
            CourseCategory parent = categoryMapper.selectById(category.getParentId());
            if (parent == null) throw BizException.badRequest("父分类不存在");
            // 只允许 2 级
            if (parent.getParentId() != null && parent.getParentId() != 0L) {
                throw BizException.badRequest("只支持两级分类，不允许再下钻");
            }
        }
        if (category.getSort() == null) category.setSort(0);
        if (category.getStatus() == null) category.setStatus(1);
        category.setCreateTime(LocalDateTime.now());
        category.setUpdateTime(LocalDateTime.now());
        category.setDeleted(0);
        categoryMapper.insert(category);
    }

    @Override
    public void update(CourseCategory category) {
        if (category.getId() == null) throw BizException.badRequest("id 必填");
        CourseCategory exist = categoryMapper.selectById(category.getId());
        if (exist == null) throw BizException.notFound("分类不存在");
        // 不允许把分类挂到自己或自己的后代
        if (category.getParentId() != null && category.getParentId() != 0L) {
            if (category.getParentId().equals(category.getId())) {
                throw BizException.badRequest("不能把自己设为父分类");
            }
            if (category.getParentId() != 0L) {
                CourseCategory parent = categoryMapper.selectById(category.getParentId());
                if (parent == null) throw BizException.badRequest("父分类不存在");
                if (parent.getParentId() != null && parent.getParentId() != 0L) {
                    throw BizException.badRequest("只支持两级分类");
                }
            }
        }
        category.setUpdateTime(LocalDateTime.now());
        // 不允许通过 update 改 createTime / deleted
        category.setCreateTime(null);
        category.setDeleted(null);
        categoryMapper.updateById(category);
    }

    @Override
    public void delete(Long id) {
        // 1. 有子分类禁止删
        Long childCount = categoryMapper.selectCount(
                new LambdaQueryWrapper<CourseCategory>().eq(CourseCategory::getParentId, id));
        if (childCount != null && childCount > 0) {
            throw BizException.conflict("该分类下还有子分类，请先删除子分类");
        }
        // 2. 逻辑删除
        categoryMapper.deleteById(id);
    }

    @Override
    public void toggleStatus(Long id, Integer status) {
        CourseCategory exist = categoryMapper.selectById(id);
        if (exist == null) throw BizException.notFound("分类不存在");
        if (status == null || (status != 0 && status != 1)) {
            throw BizException.badRequest("status 必须为 0 或 1");
        }
        CourseCategory upd = new CourseCategory();
        upd.setId(id);
        upd.setStatus(status);
        upd.setUpdateTime(LocalDateTime.now());
        categoryMapper.updateById(upd);
    }
}
