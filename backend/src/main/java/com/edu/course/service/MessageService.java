package com.edu.course.service;

import com.edu.course.dto.MessageSendRequest;
import com.edu.course.vo.MessageConversationVO;
import com.edu.course.vo.MessageVO;

import java.util.List;

public interface MessageService {
    /** 当前用户的会话列表（按对方分组） */
    List<MessageConversationVO> conversations(Long userId);

    /** 与某人的会话详情（树形） */
    List<MessageVO> thread(Long userId, Long peerId, Long courseId);

    /** 发送（支持回复 parentId） */
    MessageVO send(MessageSendRequest req, Long userId, String role);

    /** 把某会话的所有留言标记已读 */
    void markRead(Long userId, Long peerId, Long courseId);

    /** 当前用户未读总数 */
    long unreadCount(Long userId);
}