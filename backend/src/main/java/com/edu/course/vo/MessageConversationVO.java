package com.edu.course.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会话概要（左侧列表）
 */
@Data
public class MessageConversationVO {
    private Long peerId;
    private String peerName;
    private String peerRole;
    private Long courseId;
    private String courseTitle;
    private String lastContent;
    private LocalDateTime lastTime;
    private Integer unreadCount;
}