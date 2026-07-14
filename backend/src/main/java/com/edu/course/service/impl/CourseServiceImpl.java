package com.edu.course.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.edu.course.common.BizException;
import com.edu.course.common.PageResult;
import com.edu.course.dto.CourseQuery;
import com.edu.course.entity.Course;
import com.edu.course.entity.CourseCategory;
import com.edu.course.entity.CourseChapter;
import com.edu.course.entity.StudentCourse;
import com.edu.course.entity.SysUser;
import com.edu.course.mapper.CourseCategoryMapper;
import com.edu.course.mapper.CourseChapterMapper;
import com.edu.course.mapper.CourseMapper;
import com.edu.course.mapper.StudentCourseMapper;
import com.edu.course.mapper.SysUserMapper;
import com.edu.course.service.CourseService;
import com.edu.course.vo.ChapterVO;
import com.edu.course.vo.CourseVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 课程服务实现
 */
@Service
@RequiredArgsConstructor
public class CourseServiceImpl implements CourseService {

    private final CourseMapper courseMapper;
    private final CourseCategoryMapper categoryMapper;
    private final CourseChapterMapper chapterMapper;
    private final SysUserMapper userMapper;
    private final StudentCourseMapper studentCourseMapper;

    @Override
    public PageResult<CourseVO> page(CourseQuery query) {
        // 1. 构造查询条件
        LambdaQueryWrapper<Course> wrapper = new LambdaQueryWrapper<>();
        if (query.getKeyword() != null && !query.getKeyword().isBlank()) {
            wrapper.like(Course::getTitle, query.getKeyword().trim());
        }
        if (query.getCategoryId() != null) {
            wrapper.eq(Course::getCategoryId, query.getCategoryId());
        }
        if (query.getTeacherId() != null) {
            wrapper.eq(Course::getTeacherId, query.getTeacherId());
        }
        if (query.getStatus() != null) {
            wrapper.eq(Course::getStatus, query.getStatus());
        }
        wrapper.orderByDesc(Course::getId);

        // 2. 分页查询
        Page<Course> page = courseMapper.selectPage(
                new Page<>(query.getCurrent(), query.getSize()), wrapper);

        // 3. 转 VO（批量查分类、教师）
        List<Course> records = page.getRecords();
        if (records.isEmpty()) {
            PageResult<CourseVO> empty = new PageResult<>();
            empty.setRecords(Collections.emptyList());
            empty.setTotal(page.getTotal());
            empty.setCurrent(page.getCurrent());
            empty.setSize(page.getSize());
            return empty;
        }
        Set<Long> categoryIds = records.stream().map(Course::getCategoryId).collect(Collectors.toSet());
        Set<Long> teacherIds = records.stream().map(Course::getTeacherId).collect(Collectors.toSet());
        Map<Long, String> categoryMap = categoryMapper.selectBatchIds(categoryIds).stream()
                .collect(Collectors.toMap(CourseCategory::getId, CourseCategory::getName));
        Map<Long, String> teacherMap = userMapper.selectBatchIds(teacherIds).stream()
                .collect(Collectors.toMap(SysUser::getId, u -> u.getRealName() != null ? u.getRealName() : u.getUsername()));

        List<CourseVO> vos = records.stream().map(c -> {
            CourseVO vo = new CourseVO();
            vo.setId(c.getId());
            vo.setCategoryId(c.getCategoryId());
            vo.setCategoryName(categoryMap.get(c.getCategoryId()));
            vo.setTeacherId(c.getTeacherId());
            vo.setTeacherName(teacherMap.get(c.getTeacherId()));
            vo.setTitle(c.getTitle());
            vo.setDescription(c.getDescription());
            vo.setCover(c.getCover());
            vo.setPrice(c.getPrice());
            vo.setDurationSec(c.getDurationSec());
            vo.setChapterCount(c.getChapterCount());
            vo.setStatus(c.getStatus());
            vo.setStatusName(statusName(c.getStatus()));
            vo.setEnrollCount(countEnroll(c.getId()));
            vo.setCreateTime(c.getCreateTime());
            return vo;
        }).collect(Collectors.toList());

        Page<CourseVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(vos);
        return PageResult.of(voPage);
    }

    @Override
    public CourseVO detail(Long id) {
        Course c = courseMapper.selectById(id);
        if (c == null) throw BizException.notFound("课程不存在");
        CourseVO vo = new CourseVO();
        vo.setId(c.getId());
        vo.setCategoryId(c.getCategoryId());
        CourseCategory cat = categoryMapper.selectById(c.getCategoryId());
        if (cat != null) vo.setCategoryName(cat.getName());
        vo.setTeacherId(c.getTeacherId());
        SysUser teacher = userMapper.selectById(c.getTeacherId());
        if (teacher != null) vo.setTeacherName(teacher.getRealName() != null ? teacher.getRealName() : teacher.getUsername());
        vo.setTitle(c.getTitle());
        vo.setDescription(c.getDescription());
        vo.setCover(c.getCover());
        vo.setPrice(c.getPrice());
        vo.setDurationSec(c.getDurationSec());
        vo.setChapterCount(c.getChapterCount());
        vo.setStatus(c.getStatus());
        vo.setStatusName(statusName(c.getStatus()));
        vo.setEnrollCount(countEnroll(id));
        vo.setCreateTime(c.getCreateTime());
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void add(Course course) {
        if (course.getTitle() == null || course.getTitle().isBlank()) {
            throw BizException.badRequest("课程名不能为空");
        }
        if (course.getCategoryId() == null) {
            throw BizException.badRequest("分类不能为空");
        }
        if (course.getTeacherId() == null) {
            throw BizException.badRequest("教师 id 不能为空");
        }
        if (course.getPrice() == null) course.setPrice(BigDecimal.ZERO);
        if (course.getStatus() == null) course.setStatus(0); // 默认下架
        if (course.getChapterCount() == null) course.setChapterCount(0);
        if (course.getDurationSec() == null) course.setDurationSec(0);
        course.setCreateTime(LocalDateTime.now());
        course.setUpdateTime(LocalDateTime.now());
        course.setDeleted(0);
        courseMapper.insert(course);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Course course) {
        if (course.getId() == null) throw BizException.badRequest("id 必填");
        Course exist = courseMapper.selectById(course.getId());
        if (exist == null) throw BizException.notFound("课程不存在");
        course.setUpdateTime(LocalDateTime.now());
        // 不允许改 teacherId / createTime / deleted
        course.setTeacherId(null);
        course.setCreateTime(null);
        course.setDeleted(null);
        courseMapper.updateById(course);
    }

    @Override
    public void delete(Long id, Long currentUserId, String currentRole) {
        Course exist = courseMapper.selectById(id);
        if (exist == null) throw BizException.notFound("课程不存在");
        // 权限：教师只能删自己的，管理员可删任意
        if (!"ADMIN".equals(currentRole) && !exist.getTeacherId().equals(currentUserId)) {
            throw BizException.forbidden("无权删除该课程");
        }
        // 章节也要一起删
        chapterMapper.delete(new LambdaQueryWrapper<CourseChapter>().eq(CourseChapter::getCourseId, id));
        courseMapper.deleteById(id);
    }

    @Override
    public void changeStatus(Long id, Integer status, Long currentUserId, String currentRole) {
        Course exist = courseMapper.selectById(id);
        if (exist == null) throw BizException.notFound("课程不存在");
        if (!"ADMIN".equals(currentRole) && !exist.getTeacherId().equals(currentUserId)) {
            throw BizException.forbidden("无权操作该课程");
        }
        if (status == null || status < 0 || status > 2) {
            throw BizException.badRequest("status 必须在 0-2");
        }
        Course upd = new Course();
        upd.setId(id);
        upd.setStatus(status);
        upd.setUpdateTime(LocalDateTime.now());
        courseMapper.updateById(upd);
    }

    @Override
    public List<CourseVO> myCourses(Long teacherId) {
        List<Course> list = courseMapper.selectList(
                new LambdaQueryWrapper<Course>()
                        .eq(Course::getTeacherId, teacherId)
                        .orderByDesc(Course::getId));
        if (list.isEmpty()) return Collections.emptyList();
        SysUser teacher = userMapper.selectById(teacherId);
        String teacherName = teacher == null ? "" :
                (teacher.getRealName() != null ? teacher.getRealName() : teacher.getUsername());
        return list.stream().map(c -> {
            CourseVO vo = new CourseVO();
            vo.setId(c.getId());
            vo.setTitle(c.getTitle());
            vo.setCover(c.getCover());
            vo.setStatus(c.getStatus());
            vo.setStatusName(statusName(c.getStatus()));
            vo.setChapterCount(c.getChapterCount());
            vo.setTeacherId(teacherId);
            vo.setTeacherName(teacherName);
            vo.setCategoryId(c.getCategoryId());
            vo.setCreateTime(c.getCreateTime());
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public List<ChapterVO> chapterTree(Long courseId) {
        List<CourseChapter> all = chapterMapper.selectList(
                new LambdaQueryWrapper<CourseChapter>()
                        .eq(CourseChapter::getCourseId, courseId)
                        .orderByAsc(CourseChapter::getSort)
                        .orderByAsc(CourseChapter::getId));
        Map<Long, ChapterVO> map = all.stream().collect(Collectors.toMap(
                CourseChapter::getId,
                ch -> {
                    ChapterVO v = new ChapterVO();
                    v.setId(ch.getId());
                    v.setCourseId(ch.getCourseId());
                    v.setParentId(ch.getParentId());
                    v.setTitle(ch.getTitle());
                    v.setSort(ch.getSort());
                    return v;
                }
        ));
        List<ChapterVO> roots = new ArrayList<>();
        for (CourseChapter ch : all) {
            ChapterVO node = map.get(ch.getId());
            if (ch.getParentId() == null || ch.getParentId() == 0L) {
                roots.add(node);
            } else {
                ChapterVO parent = map.get(ch.getParentId());
                if (parent != null) parent.getChildren().add(node);
                else roots.add(node);
            }
        }
        return roots;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveChapter(Long id, Long courseId, Long parentId, String title, Integer sort) {
        if (title == null || title.isBlank()) throw BizException.badRequest("章节标题不能为空");
        if (courseId == null) throw BizException.badRequest("课程 id 必填");
        if (parentId == null) parentId = 0L;
        if (parentId != 0L) {
            CourseChapter parent = chapterMapper.selectById(parentId);
            if (parent == null) throw BizException.badRequest("父章节不存在");
            if (parent.getParentId() != null && parent.getParentId() != 0L) {
                throw BizException.badRequest("只支持两级章节");
            }
        }
        if (sort == null) sort = 0;
        if (id == null) {
            // 新增
            CourseChapter ch = new CourseChapter();
            ch.setCourseId(courseId);
            ch.setParentId(parentId);
            ch.setTitle(title);
            ch.setSort(sort);
            ch.setCreateTime(LocalDateTime.now());
            ch.setUpdateTime(LocalDateTime.now());
            ch.setDeleted(0);
            chapterMapper.insert(ch);
            // 同步课程章节数
            incrChapterCount(courseId);
        } else {
            // 更新
            CourseChapter exist = chapterMapper.selectById(id);
            if (exist == null) throw BizException.notFound("章节不存在");
            CourseChapter upd = new CourseChapter();
            upd.setId(id);
            upd.setTitle(title);
            upd.setSort(sort);
            upd.setUpdateTime(LocalDateTime.now());
            chapterMapper.updateById(upd);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteChapter(Long id) {
        CourseChapter exist = chapterMapper.selectById(id);
        if (exist == null) throw BizException.notFound("章节不存在");
        // 有子章节禁止删
        Long childCount = chapterMapper.selectCount(
                new LambdaQueryWrapper<CourseChapter>().eq(CourseChapter::getParentId, id));
        if (childCount != null && childCount > 0) {
            throw BizException.conflict("该章节下还有子章节，请先删除子章节");
        }
        // 阶段 1 简化：暂不校验视频/课件（学生端还没用），阶段 2 学习域会校验
        chapterMapper.deleteById(id);
        decrChapterCount(exist.getCourseId());
    }

    /** 章节数 +1（带边界保护，不低于 0） */
    private void incrChapterCount(Long courseId) {
        Course c = courseMapper.selectById(courseId);
        if (c == null) return;
        Course upd = new Course();
        upd.setId(courseId);
        upd.setChapterCount((c.getChapterCount() == null ? 0 : c.getChapterCount()) + 1);
        courseMapper.updateById(upd);
    }

    private void decrChapterCount(Long courseId) {
        Course c = courseMapper.selectById(courseId);
        if (c == null) return;
        int n = (c.getChapterCount() == null ? 0 : c.getChapterCount()) - 1;
        if (n < 0) n = 0;
        Course upd = new Course();
        upd.setId(courseId);
        upd.setChapterCount(n);
        courseMapper.updateById(upd);
    }

    /** 统计课程的选课人数（含已完成） */
    private int countEnroll(Long courseId) {
        Long n = studentCourseMapper.selectCount(
                new LambdaQueryWrapper<StudentCourse>().eq(StudentCourse::getCourseId, courseId));
        return n == null ? 0 : Math.toIntExact(n);
    }

    private String statusName(Integer status) {
        if (status == null) return "未知";
        return switch (status) {
            case 0 -> "下架";
            case 1 -> "已上架";
            case 2 -> "审核中";
            default -> "未知";
        };
    }
}
