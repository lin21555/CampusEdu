package com.edu.course.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.edu.course.common.PageResult;
import com.edu.course.dto.CourseQuery;
import com.edu.course.entity.Course;
import com.edu.course.vo.CourseVO;
import com.edu.course.vo.ChapterVO;

import java.util.List;

/**
 * 课程服务接口
 */
public interface CourseService {

    /** 分页查询（含分类/教师名/选课数） */
    PageResult<CourseVO> page(CourseQuery query);

    /** 课程详情 */
    CourseVO detail(Long id);

    /** 教师新增课程（status=0 下架） */
    void add(Course course);

    /** 教师更新自己的课程 */
    void update(Course course);

    /** 删除（教师自己的 / 管理员任何） */
    void delete(Long id, Long currentUserId, String currentRole);

    /** 上下架 / 审核 */
    void changeStatus(Long id, Integer status, Long currentUserId, String currentRole);

    /** 教师端：拿自己教的所有课程 */
    List<CourseVO> myCourses(Long teacherId);

    /** 章节树（按课程） */
    List<ChapterVO> chapterTree(Long courseId);

    /** 新增 / 更新章节 */
    void saveChapter(Long id, Long courseId, Long parentId, String title, Integer sort);

    /** 删除章节（无视频/课件时允许） */
    void deleteChapter(Long id);
}
