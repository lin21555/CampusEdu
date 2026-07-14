package com.edu.course.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.edu.course.common.BizException;
import com.edu.course.dto.MessageSendRequest;
import com.edu.course.entity.Course;
import com.edu.course.entity.Message;
import com.edu.course.entity.SysUser;
import com.edu.course.mapper.CourseMapper;
import com.edu.course.mapper.MessageMapper;
import com.edu.course.mapper.SysUserMapper;
import com.edu.course.service.MessageService;
import com.edu.course.vo.MessageConversationVO;
import com.edu.course.vo.MessageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 留言服务
 * - 一级留言无 parentId
 * - 多级回复（最多 3 层），按创建时间正序
 * - 会话按"对方 id + 课程 id"分组
 */
@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    private final MessageMapper messageMapper;
    private final SysUserMapper userMapper;
    private final CourseMapper courseMapper;

    @Override
    public List<MessageConversationVO> conversations(Long userId) {
        // 我参与的所有留言
        List<Message> all = messageMapper.selectList(
                new LambdaQueryWrapper<Message>()
                        .and(w -> w.eq(Message::getSenderId, userId).or().eq(Message::getReceiverId, userId))
                        .orderByDesc(Message::getCreateTime));
        // 按 (peerId, courseId) 分组
        Map<String, MessageConversationVO> map = new LinkedHashMap<>();
        for (Message m : all) {
            Long peerId = m.getSenderId().equals(userId) ? m.getReceiverId() : m.getSenderId();
            Long courseId = m.getCourseId();
            String key = peerId + ":" + (courseId == null ? 0 : courseId);
            if (map.containsKey(key)) continue; // 最新一条已经加入
            SysUser peer = userMapper.selectById(peerId);
            String peerRole = userMapper.getRoleCode(peerId);
            String peerName = peer == null ? ("#" + peerId) : (peer.getRealName() != null && !peer.getRealName().isBlank() ? peer.getRealName() : peer.getUsername());
            String courseTitle = courseId == null ? null : courseTitleOf(courseId);
            MessageConversationVO vo = new MessageConversationVO();
            vo.setPeerId(peerId);
            vo.setPeerName(peerName);
            vo.setPeerRole(peerRole);
            vo.setCourseId(courseId);
            vo.setCourseTitle(courseTitle);
            vo.setLastContent(m.getContent());
            vo.setLastTime(m.getCreateTime());
            map.put(key, vo);
        }
        // 计算每个会话的未读
        for (MessageConversationVO vo : map.values()) {
            LambdaQueryWrapper<Message> uw = new LambdaQueryWrapper<Message>()
                    .eq(Message::getSenderId, vo.getPeerId())
                    .eq(Message::getReceiverId, userId)
                    .eq(Message::getIsRead, 0);
            if (vo.getCourseId() == null) uw.isNull(Message::getCourseId);
            else uw.eq(Message::getCourseId, vo.getCourseId());
            Long cnt = messageMapper.selectCount(uw);
            vo.setUnreadCount(cnt == null ? 0 : cnt.intValue());
        }
        return new ArrayList<>(map.values());
    }

    @Override
    public List<MessageVO> thread(Long userId, Long peerId, Long courseId) {
        List<Message> all = messageMapper.selectList(
                new LambdaQueryWrapper<Message>()
                        .and(w -> w.and(q -> q.eq(Message::getSenderId, userId).eq(Message::getReceiverId, peerId))
                                .or(q -> q.eq(Message::getSenderId, peerId).eq(Message::getReceiverId, userId)))
                        .eq(courseId != null, Message::getCourseId, courseId)
                        .isNull(courseId == null, Message::getCourseId)
                        .orderByAsc(Message::getCreateTime));
        if (all.isEmpty()) return new ArrayList<>();
        // 转 VO
        Map<Long, MessageVO> voMap = new HashMap<>();
        for (Message m : all) {
            MessageVO vo = toVO(m);
            vo.setReplies(new ArrayList<>());
            voMap.put(m.getId(), vo);
        }
        // 拼树（最多 3 层）
        List<MessageVO> roots = new ArrayList<>();
        for (Message m : all) {
            MessageVO vo = voMap.get(m.getId());
            if (m.getParentId() == null) {
                roots.add(vo);
            } else {
                MessageVO parent = voMap.get(m.getParentId());
                if (parent != null) {
                    parent.getReplies().add(vo);
                } else {
                    roots.add(vo);
                }
            }
        }
        return roots;
    }

    @Override
    public MessageVO send(MessageSendRequest req, Long userId, String role) {
        // 收件人必须存在
        SysUser recv = userMapper.selectById(req.getReceiverId());
        if (recv == null) throw BizException.notFound("收件人不存在");
        String recvRole = userMapper.getRoleCode(req.getReceiverId());
        // 校验权限：留言仅允许 STUDENT ↔ TEACHER；ADMIN 也允许
        if (!"ADMIN".equals(role) && "STUDENT".equals(role) && !"TEACHER".equals(recvRole)) {
            throw BizException.forbidden("学生只能给教师留言");
        }
        if (!"ADMIN".equals(role) && "TEACHER".equals(role) && !"STUDENT".equals(recvRole)) {
            throw BizException.forbidden("教师只能回复学生");
        }
        // 回复时校验 parent
        Long parentId = req.getParentId();
        Long actualCourseId = req.getCourseId();
        if (parentId != null) {
            Message p = messageMapper.selectById(parentId);
            if (p == null) throw BizException.notFound("父留言不存在");
            // 父子双方必须包含收发双方（回复链中任意两人之间的对话）
            // 这里简化：父留言的 (senderId, receiverId) 之一必须是当前 userId，另一个必须是 req.receiverId
            boolean ok = (p.getSenderId().equals(userId) && p.getReceiverId().equals(req.getReceiverId()))
                    || (p.getReceiverId().equals(userId) && p.getSenderId().equals(req.getReceiverId()));
            if (!ok) throw BizException.badRequest("父留言与会话不匹配");
            // 限 3 层
            int depth = depthOf(parentId);
            if (depth >= 3) throw BizException.badRequest("最多支持 3 级回复");
            if (actualCourseId == null) actualCourseId = p.getCourseId();
        }
        Message m = new Message();
        m.setSenderId(userId);
        m.setReceiverId(req.getReceiverId());
        m.setCourseId(actualCourseId);
        m.setParentId(parentId);
        m.setContent(req.getContent());
        m.setIsRead(0);
        m.setCreateTime(LocalDateTime.now());
        m.setUpdateTime(LocalDateTime.now());
        m.setDeleted(0);
        messageMapper.insert(m);
        return toVO(m);
    }

    @Override
    public void markRead(Long userId, Long peerId, Long courseId) {
        com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Message> uw =
                new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Message>()
                        .set(Message::getIsRead, 1)
                        .eq(Message::getSenderId, peerId)
                        .eq(Message::getReceiverId, userId)
                        .eq(Message::getIsRead, 0);
        if (courseId == null) uw.isNull(Message::getCourseId);
        else uw.eq(Message::getCourseId, courseId);
        messageMapper.update(null, uw);
    }

    @Override
    public long unreadCount(Long userId) {
        Long cnt = messageMapper.selectCount(
                new LambdaQueryWrapper<Message>()
                        .eq(Message::getReceiverId, userId)
                        .eq(Message::getIsRead, 0));
        return cnt == null ? 0L : cnt;
    }

    // ========== helpers ==========

    private int depthOf(Long id) {
        int d = 1;
        Message m = messageMapper.selectById(id);
        while (m != null && m.getParentId() != null) {
            d++;
            if (d > 5) return d;
            m = messageMapper.selectById(m.getParentId());
        }
        return d;
    }

    private String courseTitleOf(Long id) {
        Course c = courseMapper.selectById(id);
        return c == null ? null : c.getTitle();
    }

    private MessageVO toVO(Message m) {
        MessageVO vo = new MessageVO();
        vo.setId(m.getId());
        vo.setSenderId(m.getSenderId());
        vo.setReceiverId(m.getReceiverId());
        vo.setCourseId(m.getCourseId());
        vo.setParentId(m.getParentId());
        vo.setContent(m.getContent());
        vo.setIsRead(m.getIsRead());
        vo.setCreateTime(m.getCreateTime());
        SysUser sender = userMapper.selectById(m.getSenderId());
        SysUser receiver = userMapper.selectById(m.getReceiverId());
        if (sender != null) {
            vo.setSenderName(sender.getRealName() != null && !sender.getRealName().isBlank() ? sender.getRealName() : sender.getUsername());
            vo.setSenderRole(userMapper.getRoleCode(m.getSenderId()));
        }
        if (receiver != null) {
            vo.setReceiverName(receiver.getRealName() != null && !receiver.getRealName().isBlank() ? receiver.getRealName() : receiver.getUsername());
        }
        if (m.getCourseId() != null) vo.setCourseTitle(courseTitleOf(m.getCourseId()));
        return vo;
    }
}