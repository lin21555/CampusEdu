package com.edu.course.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.edu.course.common.BizException;
import com.edu.course.entity.Course;
import com.edu.course.entity.CourseFile;
import com.edu.course.entity.CourseVideo;
import com.edu.course.entity.StudentCourse;
import com.edu.course.mapper.CourseFileMapper;
import com.edu.course.mapper.CourseMapper;
import com.edu.course.mapper.CourseVideoMapper;
import com.edu.course.mapper.StudentCourseMapper;
import com.edu.course.service.CourseFileService;
import com.edu.course.service.MinIOService;
import com.edu.course.vo.FileVO;
import com.edu.course.vo.VideoVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 视频 / 课件服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CourseFileServiceImpl implements CourseFileService {

    private final CourseVideoMapper videoMapper;
    private final CourseFileMapper fileMapper;
    private final CourseMapper courseMapper;
    private final StudentCourseMapper studentCourseMapper;
    private final MinIOService minioService;

    @Value("${minio.bucket-video}")
    private String bucketVideo;
    @Value("${minio.bucket-file}")
    private String bucketFile;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public VideoVO uploadVideo(MultipartFile file, Long courseId, Long chapterId, String title, Integer durationSec) throws Exception {
        if (file == null || file.isEmpty()) throw BizException.badRequest("文件为空");
        if (courseId == null) throw BizException.badRequest("课程 id 必填");
        String key = minioService.uploadVideo(file);
        CourseVideo v = new CourseVideo();
        v.setCourseId(courseId);
        v.setChapterId(chapterId);
        v.setTitle(title != null ? title : file.getOriginalFilename());
        v.setVideoKey(key);
        v.setSize(file.getSize());
        v.setDurationSec(durationSec == null || durationSec < 0 ? 0 : durationSec);
        v.setSort(0);
        v.setCreateTime(LocalDateTime.now());
        v.setUpdateTime(LocalDateTime.now());
        v.setDeleted(0);
        videoMapper.insert(v);
        return toVideoVO(v);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FileVO uploadFile(MultipartFile file, Long courseId, Long chapterId, String title) throws Exception {
        if (file == null || file.isEmpty()) throw BizException.badRequest("文件为空");
        if (courseId == null) throw BizException.badRequest("课程 id 必填");
        String key = minioService.uploadFile(file);
        CourseFile f = new CourseFile();
        f.setCourseId(courseId);
        f.setChapterId(chapterId);
        f.setTitle(title != null ? title : file.getOriginalFilename());
        f.setFileKey(key);
        f.setFileType(extractExt(file.getOriginalFilename()));
        f.setSize(file.getSize());
        f.setDownloadCount(0);
        f.setCreateTime(LocalDateTime.now());
        f.setUpdateTime(LocalDateTime.now());
        f.setDeleted(0);
        fileMapper.insert(f);
        return toFileVO(f);
    }

    @Override
    public List<VideoVO> videoList(Long courseId, Long userId, String role) {
        checkCourseReadAccess(courseId, userId, role);
        List<CourseVideo> list = videoMapper.selectList(
                new LambdaQueryWrapper<CourseVideo>()
                        .eq(CourseVideo::getCourseId, courseId)
                        .orderByAsc(CourseVideo::getSort)
                        .orderByAsc(CourseVideo::getId));
        return list.stream().map(this::toVideoVO).collect(Collectors.toList());
    }

    @Override
    public List<FileVO> fileList(Long courseId, Long userId, String role) {
        checkCourseReadAccess(courseId, userId, role);
        List<CourseFile> list = fileMapper.selectList(
                new LambdaQueryWrapper<CourseFile>()
                        .eq(CourseFile::getCourseId, courseId)
                        .orderByDesc(CourseFile::getId));
        return list.stream().map(this::toFileVO).collect(Collectors.toList());
    }

    @Override
    public void deleteVideo(Long id, Long userId, String role) {
        CourseVideo v = videoMapper.selectById(id);
        if (v == null) throw BizException.notFound("视频不存在");
        checkCourseWriteAccess(v.getCourseId(), userId, role);
        minioService.removeObject(bucketVideo, v.getVideoKey());
        videoMapper.deleteById(id);
    }

    @Override
    public void deleteFile(Long id, Long userId, String role) {
        CourseFile f = fileMapper.selectById(id);
        if (f == null) throw BizException.notFound("课件不存在");
        checkCourseWriteAccess(f.getCourseId(), userId, role);
        minioService.removeObject(bucketFile, f.getFileKey());
        fileMapper.deleteById(id);
    }

    @Override
    public void incFileDownload(Long id) {
        CourseFile f = fileMapper.selectById(id);
        if (f == null) return;
        CourseFile upd = new CourseFile();
        upd.setId(id);
        upd.setDownloadCount((f.getDownloadCount() == null ? 0 : f.getDownloadCount()) + 1);
        upd.setUpdateTime(LocalDateTime.now());
        fileMapper.updateById(upd);
    }

    // ========== helpers ==========

    private VideoVO toVideoVO(CourseVideo v) {
        VideoVO vo = new VideoVO();
        vo.setId(v.getId());
        vo.setCourseId(v.getCourseId());
        vo.setChapterId(v.getChapterId());
        vo.setTitle(v.getTitle());
        vo.setDurationSec(v.getDurationSec());
        vo.setSize(v.getSize());
        vo.setSort(v.getSort());
        vo.setPlayUrl(minioService.presignGet(bucketVideo, v.getVideoKey()));
        vo.setCreateTime(v.getCreateTime());
        return vo;
    }

    private FileVO toFileVO(CourseFile f) {
        FileVO vo = new FileVO();
        vo.setId(f.getId());
        vo.setCourseId(f.getCourseId());
        vo.setChapterId(f.getChapterId());
        vo.setTitle(f.getTitle());
        vo.setFileType(f.getFileType());
        vo.setSize(f.getSize());
        vo.setDownloadCount(f.getDownloadCount() == null ? 0 : f.getDownloadCount());
        vo.setDownloadUrl(minioService.presignGet(bucketFile, f.getFileKey()));
        vo.setCreateTime(f.getCreateTime());
        return vo;
    }

    /** 教师只能看自己的；学生只能看已上架 + 已选课的；管理员可看所有 */
    private void checkCourseReadAccess(Long courseId, Long userId, String role) {
        Course c = courseMapper.selectById(courseId);
        if (c == null) throw BizException.notFound("课程不存在");
        if ("ADMIN".equals(role)) return;
        if ("TEACHER".equals(role)) {
            if (!c.getTeacherId().equals(userId)) {
                throw BizException.forbidden("无权查看该课程的视频/课件");
            }
            return;
        }
        // 学生：仅上架
        if (c.getStatus() == null || c.getStatus() != 1) {
            throw BizException.forbidden("课程未上架");
        }
        // 学生必须已选课才能看视频/课件
        Long cnt = studentCourseMapper.selectCount(
                new LambdaQueryWrapper<StudentCourse>()
                        .eq(StudentCourse::getUserId, userId)
                        .eq(StudentCourse::getCourseId, courseId));
        if (cnt == null || cnt == 0) {
            throw BizException.forbidden("请先选课");
        }
    }

    /** 教师只能操作自己的；管理员可操作所有 */
    private void checkCourseWriteAccess(Long courseId, Long userId, String role) {
        Course c = courseMapper.selectById(courseId);
        if (c == null) throw BizException.notFound("课程不存在");
        if ("ADMIN".equals(role)) return;
        if ("TEACHER".equals(role) && c.getTeacherId().equals(userId)) return;
        throw BizException.forbidden("无权操作该课程的视频/课件");
    }

    private String extractExt(String name) {
        if (name == null) return "";
        int dot = name.lastIndexOf('.');
        if (dot < 0) return "";
        return name.substring(dot + 1).toLowerCase();
    }
}
