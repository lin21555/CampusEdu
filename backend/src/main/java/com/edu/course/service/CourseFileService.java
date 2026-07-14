package com.edu.course.service;

import com.edu.course.vo.FileVO;
import com.edu.course.vo.VideoVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 视频 / 课件 服务接口
 */
public interface CourseFileService {

    /** 上传视频 */
    VideoVO uploadVideo(MultipartFile file, Long courseId, Long chapterId, String title, Integer durationSec) throws Exception;

    /** 上传课件 */
    FileVO uploadFile(MultipartFile file, Long courseId, Long chapterId, String title) throws Exception;

    /** 课程下的视频列表（含播放 URL） */
    List<VideoVO> videoList(Long courseId, Long userId, String role);

    /** 课程下的课件列表（含下载 URL） */
    List<FileVO> fileList(Long courseId, Long userId, String role);

    /** 删除视频 */
    void deleteVideo(Long id, Long userId, String role);

    /** 删除课件 */
    void deleteFile(Long id, Long userId, String role);

    /** 课件下载计数 +1 */
    void incFileDownload(Long id);
}
