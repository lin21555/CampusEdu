package com.edu.course.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 留言 VO（含树形子留言）
 */
@Data
public class MessageVO {
    private Long id;
    private Long senderId;
    private String senderName;
    private String senderRole;
    private Long receiverId;
    private String receiverName;
    private Long courseId;
    private String courseTitle;
    private Long parentId;
    private String content;
    private Integer isRead;
    private LocalDateTime createTime;
    private List<MessageVO> replies;
}