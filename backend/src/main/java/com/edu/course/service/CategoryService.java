package com.edu.course.service;

import com.edu.course.entity.CourseCategory;
import com.edu.course.vo.CategoryTreeNodeVO;

import java.util.List;

/**
 * 课程分类服务接口
 */
public interface CategoryService {

    /** 获取分类树（禁用节点保留展示） */
    List<CategoryTreeNodeVO> tree();

    /** 新增分类 */
    void add(CourseCategory category);

    /** 更新分类 */
    void update(CourseCategory category);

    /** 删除分类（一级分类有子分类时禁止删；无子分类可删） */
    void delete(Long id);

    /** 启用 / 禁用 */
    void toggleStatus(Long id, Integer status);
}
