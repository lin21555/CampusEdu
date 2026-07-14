package com.edu.course.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学习笔记 VO
 */
@Data
public class NoteVO {
    private Long id;
    private Long userId;
    private Long courseId;
    private Long videoId;
    /** 关联视频标题（方便前端展示） */
    private String videoTitle;
    private String content;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}