package com.edu.course.controller;

import com.edu.course.common.Result;
import com.edu.course.dto.MessageSendRequest;
import com.edu.course.dto.UserSimpleVO;
import com.edu.course.entity.SysUser;
import com.edu.course.mapper.SysUserMapper;
import com.edu.course.service.MessageService;
import com.edu.course.util.SecurityUtil;
import com.edu.course.vo.MessageConversationVO;
import com.edu.course.vo.MessageVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/**
 * 留言接口（学生 ↔ 教师）
 */
@RestController
@RequestMapping("/api/message")
@PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;
    private final SysUserMapper userMapper;

    /** 我的会话列表（左侧） */
    @GetMapping("/conversations")
    public Result<List<MessageConversationVO>> conversations() {
        return Result.success(messageService.conversations(SecurityUtil.currentUserId()));
    }

    /** 与某人的会话详情 */
    @GetMapping("/thread")
    public Result<List<MessageVO>> thread(@RequestParam Long peerId,
                                          @RequestParam(required = false) Long courseId) {
        return Result.success(messageService.thread(SecurityUtil.currentUserId(), peerId, courseId));
    }

    /** 发送 / 回复 */
    @PostMapping
    public Result<MessageVO> send(@Valid @RequestBody MessageSendRequest req) {
        return Result.success(messageService.send(req, SecurityUtil.currentUserId(), SecurityUtil.currentRole()));
    }

    /** 标记已读 */
    @PostMapping("/read")
    public Result<Void> markRead(@RequestParam Long peerId,
                                 @RequestParam(required = false) Long courseId) {
        messageService.markRead(SecurityUtil.currentUserId(), peerId, courseId);
        return Result.success();
    }

    /** 未读总数（顶栏红点） */
    @GetMapping("/unread-count")
    public Result<Long> unreadCount() {
        return Result.success(messageService.unreadCount(SecurityUtil.currentUserId()));
    }

    /** 可选收件人列表（按角色过滤） */
    @GetMapping("/peers")
    public Result<List<UserSimpleVO>> peers() {
        String role = SecurityUtil.currentRole();
        String targetRole;
        if ("STUDENT".equals(role)) targetRole = "TEACHER";
        else if ("TEACHER".equals(role)) targetRole = "STUDENT";
        else targetRole = "STUDENT"; // ADMIN 默认看学生
        List<SysUser> users = userMapper.listByRole(targetRole);
        List<UserSimpleVO> list = new ArrayList<>();
        for (SysUser u : users) {
            UserSimpleVO vo = new UserSimpleVO();
            vo.setId(u.getId());
            vo.setUsername(u.getUsername());
            vo.setRealName(u.getRealName());
            vo.setRole(targetRole);
            list.add(vo);
        }
        return Result.success(list);
    }
}