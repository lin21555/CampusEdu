package com.edu.course.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.edu.course.common.BizException;
import com.edu.course.entity.Course;
import com.edu.course.entity.CourseVideo;
import com.edu.course.entity.StudentCourse;
import com.edu.course.entity.StudyProgress;
import com.edu.course.mapper.CourseMapper;
import com.edu.course.mapper.CourseVideoMapper;
import com.edu.course.mapper.StudentCourseMapper;
import com.edu.course.mapper.StudyProgressMapper;
import com.edu.course.service.LearnService;
import com.edu.course.vo.EnrolledCourseVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 学习域服务实现 - 选课部分
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LearnServiceImpl implements LearnService {

    private final StudentCourseMapper studentCourseMapper;
    private final CourseMapper courseMapper;
    private final CourseVideoMapper videoMapper;
    private final StudyProgressMapper progressMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void enroll(Long userId, Long courseId) {
        if (userId == null || courseId == null) {
            throw BizException.badRequest("参数缺失");
        }
        // 课程必须存在且已上架
        Course c = courseMapper.selectById(courseId);
        if (c == null) throw BizException.notFound("课程不存在");
        if (c.getStatus() == null || c.getStatus() != 1) {
            throw BizException.badRequest("课程未上架，无法选课");
        }
        // 看是否有未删除的选课记录
        StudentCourse active = studentCourseMapper.selectOne(
                new LambdaQueryWrapper<StudentCourse>()
                        .eq(StudentCourse::getUserId, userId)
                        .eq(StudentCourse::getCourseId, courseId)
                        .eq(StudentCourse::getDeleted, 0));
        if (active != null) {
            throw BizException.conflict("已选过该课程");
        }
        // 看是否有软删除的历史记录（退课后重新选课），有则复活
        StudentCourse tomb = studentCourseMapper.selectAny(userId, courseId);
        if (tomb != null) {
            studentCourseMapper.revive(tomb.getId());
            log.info("学生 {} 复活选课记录 {}", userId, courseId);
            return;
        }
        StudentCourse sc = new StudentCourse();
        sc.setUserId(userId);
        sc.setCourseId(courseId);
        sc.setFinished(0);
        sc.setCreateTime(LocalDateTime.now());
        sc.setUpdateTime(LocalDateTime.now());
        sc.setDeleted(0);
        studentCourseMapper.insert(sc);
        log.info("学生 {} 选课 {} 成功", userId, courseId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unenroll(Long userId, Long courseId) {
        StudentCourse sc = studentCourseMapper.selectOne(
                new LambdaQueryWrapper<StudentCourse>()
                        .eq(StudentCourse::getUserId, userId)
                        .eq(StudentCourse::getCourseId, courseId));
        if (sc == null) throw BizException.notFound("未选该课程");
        studentCourseMapper.deleteById(sc.getId());
        // 顺手清掉进度（学习笔记保留）
        List<CourseVideo> videos = videoMapper.selectList(
                new LambdaQueryWrapper<CourseVideo>().eq(CourseVideo::getCourseId, courseId));
        if (!videos.isEmpty()) {
            List<Long> videoIds = videos.stream().map(CourseVideo::getId).collect(Collectors.toList());
            progressMapper.delete(new LambdaQueryWrapper<StudyProgress>()
                    .eq(StudyProgress::getUserId, userId)
                    .in(StudyProgress::getVideoId, videoIds));
        }
        log.info("学生 {} 取消选课 {}", userId, courseId);
    }

    @Override
    public boolean isEnrolled(Long userId, Long courseId) {
        if (userId == null || courseId == null) return false;
        Long count = studentCourseMapper.selectCount(
                new LambdaQueryWrapper<StudentCourse>()
                        .eq(StudentCourse::getUserId, userId)
                        .eq(StudentCourse::getCourseId, courseId));
        return count != null && count > 0;
    }

    @Override
    public List<EnrolledCourseVO> myCourses(Long userId) {
        // 1. 选课记录
        List<StudentCourse> records = studentCourseMapper.selectList(
                new LambdaQueryWrapper<StudentCourse>()
                        .eq(StudentCourse::getUserId, userId)
                        .orderByDesc(StudentCourse::getId));
        if (records.isEmpty()) return Collections.emptyList();

        // 2. 批量查课程 + 视频数 + 已学完视频数 + 进度
        Set<Long> courseIds = records.stream().map(StudentCourse::getCourseId).collect(Collectors.toSet());
        Map<Long, Course> courseMap = courseMapper.selectBatchIds(courseIds).stream()
                .collect(Collectors.toMap(Course::getId, c -> c));
        List<CourseVideo> allVideos = videoMapper.selectList(
                new LambdaQueryWrapper<CourseVideo>().in(CourseVideo::getCourseId, courseIds));
        Map<Long, List<CourseVideo>> videosByCourse = allVideos.stream()
                .collect(Collectors.groupingBy(CourseVideo::getCourseId));

        List<StudyProgress> allProgress = progressMapper.selectList(
                new LambdaQueryWrapper<StudyProgress>()
                        .eq(StudyProgress::getUserId, userId));
        Map<Long, List<StudyProgress>> progressByVideo = allProgress.stream()
                .collect(Collectors.groupingBy(StudyProgress::getVideoId));

        // 3. 组装 VO
        List<EnrolledCourseVO> vos = new ArrayList<>();
        for (StudentCourse sc : records) {
            EnrolledCourseVO vo = new EnrolledCourseVO();
            vo.setEnrollId(sc.getId());
            vo.setCourseId(sc.getCourseId());
            vo.setFinished(sc.getFinished());
            vo.setEnrollTime(sc.getCreateTime());
            Course c = courseMap.get(sc.getCourseId());
            if (c == null) continue;
            vo.setTitle(c.getTitle());
            vo.setCover(c.getCover());
            vo.setTeacherId(c.getTeacherId());
            vo.setChapterCount(c.getChapterCount());
            List<CourseVideo> vids = videosByCourse.getOrDefault(sc.getCourseId(), Collections.emptyList());
            vo.setVideoCount(vids.size());
            int finished = 0;
            for (CourseVideo v : vids) {
                List<StudyProgress> pList = progressByVideo.get(v.getId());
                if (pList != null && !pList.isEmpty() && pList.get(0).getFinished() != null && pList.get(0).getFinished() == 1) {
                    finished++;
                }
            }
            vo.setFinishedVideoCount(finished);
            vo.setProgressPercent(vids.isEmpty() ? 0 : (int) Math.round(finished * 100.0 / vids.size()));
            vos.add(vo);
        }
        return vos;
    }
}