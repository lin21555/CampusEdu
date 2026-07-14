package com.edu.course.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.edu.course.common.BizException;
import com.edu.course.common.PageResult;
import com.edu.course.dto.NoteQuery;
import com.edu.course.dto.NoteSaveRequest;
import com.edu.course.entity.CourseVideo;
import com.edu.course.entity.StudyNote;
import com.edu.course.mapper.CourseVideoMapper;
import com.edu.course.mapper.StudyNoteMapper;
import com.edu.course.service.NoteService;
import com.edu.course.vo.NoteVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 笔记服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NoteServiceImpl implements NoteService {

    private final StudyNoteMapper noteMapper;
    private final CourseVideoMapper videoMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public NoteVO save(NoteSaveRequest req, Long userId) {
        if (userId == null) throw BizException.unauthorized("未登录");
        if (req.getCourseId() == null) throw BizException.badRequest("课程 id 必填");
        if (req.getContent() == null || req.getContent().isBlank()) throw BizException.badRequest("笔记内容不能为空");
        if (req.getContent().length() > 5000) throw BizException.badRequest("笔记内容过长（>5000）");

        StudyNote n = new StudyNote();
        LocalDateTime now = LocalDateTime.now();
        if (req.getId() != null) {
            // 更新 - 校验权限
            StudyNote exist = noteMapper.selectById(req.getId());
            if (exist == null) throw BizException.notFound("笔记不存在");
            if (!exist.getUserId().equals(userId)) throw BizException.forbidden("无权修改该笔记");
            n.setId(req.getId());
            n.setContent(req.getContent());
            n.setVideoId(req.getVideoId());
            n.setUpdateTime(now);
            noteMapper.updateById(n);
            log.info("用户 {} 更新笔记 {}", userId, req.getId());
        } else {
            n.setUserId(userId);
            n.setCourseId(req.getCourseId());
            n.setVideoId(req.getVideoId());
            n.setContent(req.getContent());
            n.setCreateTime(now);
            n.setUpdateTime(now);
            n.setDeleted(0);
            noteMapper.insert(n);
            log.info("用户 {} 新增笔记 {}", userId, n.getId());
        }
        return toVO(n, null);
    }

    @Override
    public void delete(Long id, Long userId) {
        StudyNote n = noteMapper.selectById(id);
        if (n == null) throw BizException.notFound("笔记不存在");
        if (!n.getUserId().equals(userId)) throw BizException.forbidden("无权删除该笔记");
        noteMapper.deleteById(id);
    }

    @Override
    public NoteVO detail(Long id, Long userId) {
        StudyNote n = noteMapper.selectById(id);
        if (n == null) throw BizException.notFound("笔记不存在");
        if (!n.getUserId().equals(userId)) throw BizException.forbidden("无权查看");
        String videoTitle = null;
        if (n.getVideoId() != null) {
            CourseVideo v = videoMapper.selectById(n.getVideoId());
            if (v != null) videoTitle = v.getTitle();
        }
        return toVO(n, videoTitle);
    }

    @Override
    public PageResult<NoteVO> page(NoteQuery query, Long userId) {
        if (userId == null) throw BizException.unauthorized("未登录");
        LambdaQueryWrapper<StudyNote> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StudyNote::getUserId, userId);
        if (query.getCourseId() != null) wrapper.eq(StudyNote::getCourseId, query.getCourseId());
        if (query.getVideoId() != null) wrapper.eq(StudyNote::getVideoId, query.getVideoId());
        if (query.getKeyword() != null && !query.getKeyword().isBlank()) {
            wrapper.like(StudyNote::getContent, query.getKeyword().trim());
        }
        wrapper.orderByDesc(StudyNote::getId);

        Page<StudyNote> page = noteMapper.selectPage(
                new Page<>(query.getCurrent(), query.getSize()), wrapper);
        List<StudyNote> records = page.getRecords();
        if (records.isEmpty()) {
            return PageResult.of(new Page<>(page.getCurrent(), page.getSize(), page.getTotal()));
        }

        // 批量查视频标题
        Set<Long> videoIds = records.stream()
                .map(StudyNote::getVideoId).filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> videoTitleMap = videoIds.isEmpty() ? Collections.emptyMap() :
                videoMapper.selectBatchIds(videoIds).stream()
                        .collect(Collectors.toMap(CourseVideo::getId, CourseVideo::getTitle));

        Page<NoteVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        List<NoteVO> vos = records.stream().map(n -> toVO(n, videoTitleMap.get(n.getVideoId())))
                .collect(Collectors.toList());
        voPage.setRecords(vos);
        return PageResult.of(voPage);
    }

    private NoteVO toVO(StudyNote n, String videoTitle) {
        NoteVO vo = new NoteVO();
        vo.setId(n.getId());
        vo.setUserId(n.getUserId());
        vo.setCourseId(n.getCourseId());
        vo.setVideoId(n.getVideoId());
        vo.setVideoTitle(videoTitle);
        vo.setContent(n.getContent());
        vo.setCreateTime(n.getCreateTime());
        vo.setUpdateTime(n.getUpdateTime());
        return vo;
    }
}